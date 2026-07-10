package com.example.snmpv1.service;

import org.snmp4j.CommunityTarget;
import org.snmp4j.PDU;
import org.snmp4j.PDUv1;
import org.snmp4j.Snmp;
import org.snmp4j.event.ResponseEvent;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.smi.*;
import org.snmp4j.util.DefaultPDUFactory;
import org.snmp4j.util.TreeEvent;
import org.snmp4j.util.TreeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.entity.TrapRequest;
import com.example.entity.VarBind;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class SnmpV1Service {

	private final Snmp snmp;

	private final MibService mibService;

	@Value("${snmp.agent.host}")
	private String agentHost;

	@Value("${snmp.agent.port}")
	private int agentPort;

	@Value("${snmp.community}")
	private String community;

	@Value("${snmp.trap.listen-port}")
	private String trapListenPort;

	public SnmpV1Service(Snmp snmp, MibService mibService) {
		this.mibService = mibService;
		this.snmp = snmp;
	}

	private CommunityTarget<Address> target() {
		CommunityTarget<Address> target = new CommunityTarget<>();
		target.setCommunity(new OctetString(community));
		target.setAddress(GenericAddress.parse("udp:" + agentHost + "/" + agentPort));
		target.setRetries(2);
		target.setTimeout(3000);
		target.setVersion(SnmpConstants.version1);
		return target;
	}

	private CommunityTarget<Address> trapTarget() {
		CommunityTarget<Address> trapTtarget = new CommunityTarget<>();
		trapTtarget.setCommunity(new OctetString(community));
		trapTtarget.setAddress(GenericAddress.parse("udp:" + agentHost + "/" + trapListenPort));
		trapTtarget.setRetries(2);
		trapTtarget.setTimeout(3000);
		trapTtarget.setVersion(SnmpConstants.version1);
		return trapTtarget;
	}

	private String formatResult(ResponseEvent<Address> event) {
		PDU response = Optional.ofNullable(event).map(ResponseEvent::getResponse).orElse(null);

		if (response == null) {
			return "Timeout occurred";
		}

		if (response.getErrorStatus() != PDU.noError) {
			return "Error: " + response.getErrorStatusText();
		}
		// formatting the output
		VariableBinding vb = response.get(0);
		String oid = vb.getOid().toString();
		String oidName = mibService.resolveName(oid);
		String value = vb.getVariable().toString();

		return "OID : " + oid + " | OID Name : " + oidName + " | Value : " + value;
	}

	public String getNameOfOid(String oid) {
		return mibService.resolveName(oid);
	}

	public String getOrGetNext(String oid, int pduType) throws IOException {
		PDU pdu = new PDU();
		pdu.add(new VariableBinding(new OID(oid)));
		pdu.setType(pduType);

		ResponseEvent<Address> event = snmp.send(pdu, target());
		return formatResult(event);
	}

	public List<String> walk(String rootOid) throws IOException {

		TreeUtils treeUtils = new TreeUtils(snmp, new DefaultPDUFactory());

		// starts the walk from the root OID
		List<TreeEvent> events = treeUtils.getSubtree(target(), new OID(rootOid));

		List<String> results = new ArrayList<>();

		for (TreeEvent event : events) {

			if (event == null) {
				continue;
			}

			if (event.isError()) {
				results.add("Error: " + event.getErrorMessage());
				continue;
			}

			VariableBinding[] bindings = event.getVariableBindings();

			if (bindings != null) {
				for (VariableBinding vb : bindings) {
					String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
							+ " | Value: " + vb.getVariable();
					System.out.println("RES:: " + res);
					results.add(res);
					System.out.println("Variable binding:: " + vb.toString());
				}
			}
		}

		return results;
	}

	public String set(String oid, String value) throws IOException {
		PDU pdu = new PDU();
		pdu.add(new VariableBinding(new OID(oid), new OctetString(value)));
		pdu.setType(PDU.SET);

		ResponseEvent<Address> event = snmp.send(pdu, target());
		if (event != null && event.getResponse() != null) {
			PDU response = event.getResponse();
			if (response.getErrorStatus() != PDU.noError) {
				return "SET failed: " + response.getErrorStatusText();
			}
			String res = "Name: " + mibService.resolveName(response.get(0).getOid().toString()) + " | OID: " + response.get(0).getOid().toString()
					+ " | Value: " + response.get(0).getVariable();
			
			return "SET success: " + res;
		}
		return "Timeout occurred!";
	}

	public String sendTrap(TrapRequest request) throws IOException {

		String enterpriseOid = request.getEnterpriseOid();
		String agentAddr = request.getAgentAddr();
		int genericTrap = request.getGenericTrap();
		int specificTrap = request.getSpecificTrap();

		List<VarBind> varBinds = request.getVarbinds();

		PDUv1 pdu = new PDUv1();

		// Enterprise generating the trap
		pdu.setEnterprise(new OID(enterpriseOid));

		// Agent IP address
		pdu.setAgentAddress(new IpAddress(agentAddr));

		// Standard trap category (0-6)
		pdu.setGenericTrap(genericTrap);

		// Enterprise-specific trap number
		pdu.setSpecificTrap(specificTrap);

		// TimeTicks
		long uptimeTicks = ManagementFactory.getRuntimeMXBean().getUptime() / 10;

		pdu.setTimestamp(uptimeTicks);

		System.out.println("SENDING SNMPv1 TRAP......");
		System.out.println("Enterprise : " + enterpriseOid);
		System.out.println("Agent      : " + agentAddr);
		System.out.println("Generic    : " + genericTrap);
		System.out.println("Specific   : " + specificTrap);
		System.out.println("Timestamp  : " + uptimeTicks);

		System.out.println("Variable Bindings:");

		for (VarBind vb : varBinds) {

			Variable variable;

			switch (vb.getType().toUpperCase()) {

			case "INTEGER":
				variable = new Integer32(Integer.parseInt(vb.getValue()));
				break;

			case "STRING":
				variable = new OctetString(vb.getValue());
				break;

			case "OID":
				variable = new OID(vb.getValue());
				break;

			case "TIMETICKS":
				variable = new TimeTicks(Long.parseLong(vb.getValue()));
				break;

			case "IPADDRESS":
				variable = new IpAddress(vb.getValue());
				break;

			case "COUNTER32":
				variable = new Counter32(Long.parseLong(vb.getValue()));
				break;

			case "GAUGE32":
				variable = new Gauge32(Long.parseLong(vb.getValue()));
				break;

			default:
				throw new IllegalArgumentException("Unsupported variable type: " + vb.getType());
			}

			VariableBinding variableBinding = new VariableBinding(new OID(vb.getOid()), variable);

			// Add the variable binding to the trap PDU
			pdu.add(variableBinding);

			System.out.println("   " + vb.getOid() + " (" + vb.getType() + ") = " + vb.getValue());
		}

		System.out.println("Target     : " + trapTarget().getAddress());
		System.out.println();
		System.out.println("PDU size:: " + pdu.size());

		snmp.send(pdu, trapTarget());

		return "SNMPv1 trap sent successfully!";

//		// Trap payload
//		VariableBinding vb = new VariableBinding(new OID(varOid), new OctetString(varValue));
//		
//
//		pdu.add(vb);
//
//		// Debug logging
//		System.out.println("SENDING SNMPv1 TRAP......");
//		System.out.println("Enterprise : " + enterpriseOid);
//		System.out.println("Agent      : " + agentAddr);
//		System.out.println("Generic    : " + genericTrap);
//		System.out.println("Specific   : " + specificTrap);
//		System.out.println("Timestamp  : " + uptimeTicks);
//		System.out.println("VarBind    : " + varOid + " = " + varValue);
//		System.out.println("Target     : " + trapTarget().getAddress());
//		System.out.println();
//
//		snmp.send(pdu, trapTarget());
//
//		return "SNMPv1 trap sent successfully!";
	}

}
