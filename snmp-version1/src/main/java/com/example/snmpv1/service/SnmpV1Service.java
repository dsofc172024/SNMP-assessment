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

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class SnmpV1Service {

	private final Snmp snmp;

	@Value("${snmp.agent.host}")
	private String agentHost;

	@Value("${snmp.agent.port}")
	private int agentPort;

	@Value("${snmp.community}")
	private String community;

	@Value("${snmp.trap.listen-port}")
	private String trapListenPort;

	public SnmpV1Service(Snmp snmp) {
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

		return response.get(0).toString();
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
					results.add(vb.toString());
					System.out.println("Variable binding:: "+vb.toString());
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
			return "SET success: " + response.get(0);
		}
		return "Timeout occurred!";
	}

	public String sendTrap(TrapRequest request) throws IOException {
		
		String enterpriseOid = request.getEnterpriseOid();
		String agentAddr = request.getAgentAddr();
		int genericTrap = request.getGenericTrap();
		int specificTrap = request.getSpecificTrap();
		String varOid = request.getVarOid();
		String varValue = request.getVarValue();

		PDUv1 pdu = new PDUv1();

		// Enterprise generating the trap
		pdu.setEnterprise(new OID(enterpriseOid));

		// Agent IP address
		pdu.setAgentAddress(new IpAddress(agentAddr));

		// Standard trap category (0-6)
		pdu.setGenericTrap(genericTrap);

		// Enterprise-specific trap number
		pdu.setSpecificTrap(specificTrap);

		// TimeTicks (1/100 second units)
		long uptimeTicks = ManagementFactory.getRuntimeMXBean().getUptime() / 10;

		pdu.setTimestamp(uptimeTicks);

		// Trap payload
		VariableBinding vb = new VariableBinding(new OID(varOid), new OctetString(varValue));

		pdu.add(vb);

		// Debug logging
		System.out.println("SENDING SNMPv1 TRAP......");
		System.out.println("Enterprise : " + enterpriseOid);
		System.out.println("Agent      : " + agentAddr);
		System.out.println("Generic    : " + genericTrap);
		System.out.println("Specific   : " + specificTrap);
		System.out.println("Timestamp  : " + uptimeTicks);
		System.out.println("VarBind    : " + varOid + " = " + varValue);
		System.out.println("Target     : " + trapTarget().getAddress());
		System.out.println();

		snmp.send(pdu, trapTarget());

		return "SNMPv1 trap sent successfully!";
	}

	
}
