package com.example.snmpv2c.service;

import org.snmp4j.CommunityTarget;
import org.snmp4j.PDU;
import org.snmp4j.Snmp;
import org.snmp4j.event.ResponseEvent;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.smi.*;
import org.snmp4j.util.DefaultPDUFactory;
import org.snmp4j.util.TreeEvent;
import org.snmp4j.util.TreeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.entity.TrapAndInformRequest;
import com.example.entity.VarBind;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class SnmpV2cService {

	private final Snmp snmp;

	private MibService mibService;

	public SnmpV2cService(Snmp snmp, MibService mibService) {
		this.snmp = snmp;
		this.mibService = mibService;
	}

	@Value("${snmp.agent.host}")
	private String agentHost;

	@Value("${snmp.agent.port}")
	private int agentPort;

	@Value("${snmp.community}")
	private String community;

	@Value("${snmp.trap.listen-port}")
	private String trapListenPort;

	private CommunityTarget<Address> target() {
		CommunityTarget<Address> target = new CommunityTarget<>();
		target.setCommunity(new OctetString(community));
		target.setAddress(GenericAddress.parse("udp:" + agentHost + "/" + agentPort));
		target.setRetries(2);
		target.setTimeout(5000);
		target.setVersion(SnmpConstants.version2c);
		return target;
	}

	private CommunityTarget<Address> trapTarget() {
		CommunityTarget<Address> trapTtarget = new CommunityTarget<>();
		trapTtarget.setCommunity(new OctetString(community));
		trapTtarget.setAddress(GenericAddress.parse("udp:" + agentHost + "/" + trapListenPort));
		trapTtarget.setRetries(2);
		trapTtarget.setTimeout(5000);
		trapTtarget.setVersion(SnmpConstants.version2c);
		return trapTtarget;
	}

	public String getOrGetNext(String oid, int pduType) throws IOException {
		PDU pdu = new PDU();
		pdu.add(new VariableBinding(new OID(oid)));
		pdu.setType(pduType);
		String res = formatResult(snmp.send(pdu, target()));
		return res;
	}

	public List<String> getBulk(List<String> oids, int nonRepeaters, int maxRepetitions) throws IOException {

		PDU pdu = new PDU();
		pdu.setType(PDU.GETBULK);
		pdu.setNonRepeaters(nonRepeaters);
		pdu.setMaxRepetitions(maxRepetitions);
		for (String oid : oids) {
			pdu.add(new VariableBinding(new OID(oid)));
		}

		ResponseEvent<Address> event = snmp.send(pdu, target());

		List<String> results = new ArrayList<>();

		if (event == null || event.getResponse() == null) {
			results.add("Timeout occurred");
			return results;
		}

		PDU response = event.getResponse();

		for (VariableBinding vb : response.getVariableBindings()) {
			String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
					+ " | Value: " + vb.getVariable();
			System.out.println("RES:: " + res);
			results.add(res);
			System.out.println("Variable Binding: " + vb.toString());
		}

		return results;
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
		return "Timeout occurred!!";
	}

	private PDU createNotificationPdu(int type, String trapOid, long upTime, List<VarBind> varBind) {

		PDU pdu = new PDU();

		pdu.setType(type);
		pdu.add(new VariableBinding(SnmpConstants.sysUpTime, new TimeTicks(upTime)));
		pdu.add(new VariableBinding(SnmpConstants.snmpTrapOID, new OID(trapOid)));
		for (VarBind vb : varBind) {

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
				throw new IllegalArgumentException("Unsupported type: " + vb.getType());
			}

			pdu.add(new VariableBinding(new OID(vb.getOid()), variable));

		}

		return pdu;
	}

	public String sendTrapOrInform(TrapAndInformRequest request, String type) throws IOException {

		int pduType;

		if ("INFORM".equalsIgnoreCase(type)) {
			pduType = PDU.INFORM;
		} else if ("TRAP".equalsIgnoreCase(type)) {
			pduType = PDU.NOTIFICATION;
		} else {
			throw new IllegalArgumentException("Invalid notification type: " + type);
		}

		PDU pdu = createNotificationPdu(pduType, request.getTrapOid(), request.getUptime(), request.getVarBinds());

		if (pduType == PDU.NOTIFICATION) {
			snmp.send(pdu, trapTarget());
			return "SNMPv2c Trap sent successfully.";
		}

		ResponseEvent<Address> response = snmp.send(pdu, trapTarget());

		if (response == null || response.getResponse() == null) {
			return "INFORM timeout occurred";
		}

		
		PDU responsePdu = response.getResponse();

		StringBuilder result = new StringBuilder("INFORM acknowledged. Response received:\n");

		for (VariableBinding vb : responsePdu.getVariableBindings()) {

		    result.append("Name: ")
		          .append(mibService.resolveName(vb.getOid().toString()))
		          .append(" | OID: ")
		          .append(vb.getOid())
		          .append(" | Value: ")
		          .append(vb.getVariable())
		          .append("\n");
		}

		return result.toString();
	}

	public String formatResult(ResponseEvent<Address> event) {
		PDU response = Optional.ofNullable(event).map(ResponseEvent::getResponse).orElse(null);

		if (response == null) {
			return "Timeout occurred";
		}

		if (response.getErrorStatus() != PDU.noError) {
			return "Error: " + response.getErrorStatusText();
		}

		// return getNameOfOid(response.get(0).toString());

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
}
