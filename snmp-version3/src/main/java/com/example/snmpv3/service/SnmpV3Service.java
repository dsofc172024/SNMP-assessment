package com.example.snmpv3.service;

import org.snmp4j.PDU;
import org.snmp4j.ScopedPDU;
import org.snmp4j.Snmp;
import org.snmp4j.UserTarget;
import org.snmp4j.event.ResponseEvent;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.security.*;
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

@Service
public class SnmpV3Service {

	private final Snmp snmp;
	
	private final MibService mibService;

	@Value("${snmp.agent.host}")
	private String agentHost;

	@Value("${snmp.agent.port}")
	private int agentPort;

	@Value("${snmp.v3.username}")
	private String username;

	@Value("${snmp.v3.security-level}")
	private String securityLevelName;

	@Value("${snmp.v3.auth-protocol}")
	private String authProtocol;

	@Value("${snmp.v3.auth-passphrase}")
	private String authPassphrase;

	@Value("${snmp.v3.priv-protocol}")
	private String privProtocol;

	@Value("${snmp.v3.priv-passphrase}")
	private String privPassphrase;

	@Value("${snmp.v3.context-name:}")
	private String contextName;

	private volatile byte[] authoritativeEngineId;

	public SnmpV3Service(Snmp snmp, MibService mibService) {
		this.snmp = snmp;
		this.mibService = mibService;
	}

	private Address address() {
		return GenericAddress.parse("udp:" + agentHost + "/" + agentPort);
	}

	public String discoverEngineId() throws IOException {
		byte[] engineId = ensureAuthoritativeEngineId();
		if (engineId == null) {
			return "Engine ID discovery failed (timeout / no REPORT PDU received)";
		}
		return "Discovered engine ID: " + new OctetString(engineId).toHexString();
	}

	private byte[] ensureAuthoritativeEngineId() throws IOException {
		if (authoritativeEngineId != null) {
			return authoritativeEngineId;
		}

		byte[] engineId = snmp.discoverAuthoritativeEngineID(address(), 3000); // gets the engine-id
		if (engineId != null) {
			authoritativeEngineId = engineId;

			System.out.println("username:: " + username);
			System.out.println("authProtocol  = " + authProtocol);
			System.out.println("privProtocol  = " + privProtocol);
			System.out.println("authPass len  = " + authPassphrase.length());
			System.out.println("privPass len  = " + privPassphrase.length());
			System.out.println("engineId:: " + engineId);
			System.out.println("engineId len:: " + engineId.length);

			System.out.println("Setting usm in service.....");
			int count = 1;

			for (UsmUserEntry e : snmp.getUSM().getUserTable().getUserEntries()) {
				System.out.println("USM " + count + " ::" + e);
				count++;
			}
		}
		return authoritativeEngineId;
	}

	private UserTarget<Address> target() throws IOException {
		// Use for GET / GETNEXT / GETBULK / SET / WALK / INFORM.
		// These are all "confirmed" exchanges - the AGENT you're talking to is
		// authoritative,
		// so we use ITS discovered engine ID.
		UserTarget<Address> target = new UserTarget<>();
		target.setAddress(address());
		target.setRetries(2);
		target.setTimeout(10000);
		target.setVersion(SnmpConstants.version3);
		target.setSecurityModel(SecurityModel.SECURITY_MODEL_USM);
		target.setSecurityLevel(resolveSecurityLevel(securityLevelName));
		target.setSecurityName(new OctetString(username));

		byte[] engineId = ensureAuthoritativeEngineId();
		if (engineId != null) {
			target.setAuthoritativeEngineID(engineId);
		}
		return target;
	}

	private UserTarget<Address> notificationTarget(String destinationHost, int destinationPort) {
		// Use ONLY for outbound TRAP (PDU.NOTIFICATION).
		// Traps are unconfirmed - WE are authoritative, so we use OUR OWN local engine
		// ID,
		// never the remote agent's.
		UserTarget<Address> target = new UserTarget<>();
		target.setAddress(GenericAddress.parse("udp:" + destinationHost + "/" + destinationPort));
		target.setRetries(0);
		target.setTimeout(3000);
		target.setVersion(SnmpConstants.version3);
		target.setSecurityModel(SecurityModel.SECURITY_MODEL_USM);
		target.setSecurityLevel(resolveSecurityLevel(securityLevelName));
		target.setSecurityName(new OctetString(username));
		target.setAuthoritativeEngineID(snmp.getUSM().getLocalEngineID().getValue());
		return target;
	}

	private int resolveSecurityLevel(String level) {
		return switch (level) {
		case "noAuthNoPriv" -> SecurityLevel.NOAUTH_NOPRIV;
		case "authNoPriv" -> SecurityLevel.AUTH_NOPRIV;
		case "authPriv" -> SecurityLevel.AUTH_PRIV;
		default -> throw new IllegalArgumentException("Unsupported security level: " + level);
		};
	}

	private OID resolveAuthOid(String protocol) {
		return switch (protocol.toUpperCase()) {
		case "MD5" -> AuthMD5.ID;
		case "SHA", "SHA1" -> AuthSHA.ID;
		case "SHA256" -> AuthHMAC192SHA256.ID;
		case "SHA512" -> AuthHMAC384SHA512.ID;
		default -> throw new IllegalArgumentException("Unsupported auth protocol: " + protocol);
		};
	}

	private OID resolvePrivOid(String protocol) {
		return switch (protocol.toUpperCase()) {
		case "DES" -> PrivDES.ID;
		case "3DES", "DES3" -> Priv3DES.ID;
		case "AES128", "AES" -> PrivAES128.ID;
		case "AES192" -> PrivAES192.ID;
		case "AES256" -> PrivAES256.ID;
		default -> throw new IllegalArgumentException("Unsupported priv protocol: " + protocol);
		};
	}

	private ScopedPDU newPdu() {
		ScopedPDU pdu = new ScopedPDU();
		if (contextName != null && !contextName.isBlank()) {
			pdu.setContextName(new OctetString(contextName));
		}
		return pdu;
	}

	public String get(String oid, String value) throws IOException {
		ScopedPDU pdu = newPdu();
		pdu.add(new VariableBinding(new OID(oid)));
		pdu.setType(PDU.GET);

		System.out.println("Auth MD5 = " + SecurityProtocols.getInstance().getAuthenticationProtocol(AuthMD5.ID));

		System.out.println("Priv DES = " + SecurityProtocols.getInstance().getPrivacyProtocol(PrivDES.ID));
		try {
			ResponseEvent<Address> event = snmp.send(pdu, target());
			System.out.println("2:: " + event.toString());
			System.out.println("1:: " + event.getResponse());
			String res = formatSingleResult(event);
			System.out.println("Res:: " + res);
			return res;
		} catch (Exception e) {
			e.printStackTrace();
		}
		return "Errorr";
	}

	public String getNext(String oid) throws IOException {
		ScopedPDU pdu = newPdu();
		pdu.add(new VariableBinding(new OID(oid)));
		pdu.setType(PDU.GETNEXT);
		return formatSingleResult(snmp.send(pdu, target()));
	}

	public String getOrGetNext(String oid, int pduType) throws IOException {
		System.out.println("Priv DES resolvable? = " + SecurityProtocols.getInstance().getPrivacyProtocol(PrivDES.ID));
		System.out.println(
				"Auth MD5 resolvable? = " + SecurityProtocols.getInstance().getAuthenticationProtocol(AuthMD5.ID));
		ScopedPDU pdu = newPdu();
		pdu.add(new VariableBinding(new OID(oid)));
		pdu.setType(pduType);

		try {
			ResponseEvent<Address> event = snmp.send(pdu, target());

			if (event.getResponse() == null) {
				return "No response from SNMP agent";
			}

			return formatSingleResult(event);

		} catch (Exception e) {
			e.printStackTrace();
		}

		return "Error";
	}

	public List<String> getBulk(List<String> oids, int nonRepeaters, int maxRepetitions) throws IOException {
		ScopedPDU pdu = newPdu();
		for (String oid : oids) {
			pdu.add(new VariableBinding(new OID(oid)));
		}
		pdu.setType(PDU.GETBULK);
		pdu.setNonRepeaters(nonRepeaters);
		pdu.setMaxRepetitions(maxRepetitions);

		ResponseEvent<Address> event = snmp.send(pdu, target());
		List<String> results = new ArrayList<>();
		if (event != null && event.getResponse() != null) {
			for (VariableBinding vb : event.getResponse().getVariableBindings()) {
				String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
						+ " | Value: " + vb.getVariable();
				System.out.println("RES:: " + res);
				results.add(res);
				System.out.println("Variable Binding: " + vb.toString());
			}

		} else {
			results.add("No response (timeout)");
		}
		return results;
	}

	public List<String> walk(String rootOid) throws IOException {
		List<String> results = new ArrayList<>();
		DefaultPDUFactory pduFactory = new DefaultPDUFactory(PDU.GETBULK);
		if (contextName != null && !contextName.isBlank()) {
			pduFactory.setContextName(new OctetString(contextName));
		}
		TreeUtils treeUtils = new TreeUtils(snmp, pduFactory);
		List<TreeEvent> events = treeUtils.getSubtree(target(), new OID(rootOid));

		for (TreeEvent event : events) {
			if (event == null)
				continue;
			if (event.isError()) {
				results.add("Error: " + event.getErrorMessage());
				continue;
			}
			VariableBinding[] vbs = event.getVariableBindings();
			if (vbs == null)
				continue;
			
			for (VariableBinding vb : vbs) {
				String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
						+ " | Value: " + vb.getVariable();
				System.out.println("RES:: " + res);
				results.add(res);
				System.out.println("Variable binding:: " + vb.toString());
			}
		}
		return results;
	}

	public String set(String oid, String value) throws IOException {
		ScopedPDU pdu = newPdu();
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
		return "No response (timeout) - check rwuser permissions on the agent";
	}

	public String sendTrapOrInform(TrapAndInformRequest request, int pduType) throws IOException {
		System.out.println("Request arriverd: \n"+request.toString());
		
		ScopedPDU pdu = new ScopedPDU();
		pdu.setType(pduType);
		pdu.add(new VariableBinding(SnmpConstants.sysUpTime, new TimeTicks(request.getTimeStamp())));
		pdu.add(new VariableBinding(SnmpConstants.snmpTrapOID, new OID(request.getTrapOid())));

		for (VarBind vb : request.getVarBind()) {
			Variable variable = switch (vb.getType().toUpperCase()) {
			case "INTEGER" -> new Integer32(Integer.parseInt(vb.getValue()));
			case "STRING" -> new OctetString(vb.getValue());
			case "OID" -> new OID(vb.getValue());
			case "TIMETICKS" -> new TimeTicks(Long.parseLong(vb.getValue()));
			case "IPADDRESS" -> new IpAddress(vb.getValue());
			case "COUNTER32" -> new Counter32(Long.parseLong(vb.getValue()));
			case "GAUGE32" -> new Gauge32(Long.parseLong(vb.getValue()));
			default -> throw new IllegalArgumentException("Unsupported type: " + vb.getType());
			};
			pdu.add(new VariableBinding(new OID(vb.getOid()), variable));
		}

		UserTarget<Address> t = (pduType == PDU.NOTIFICATION) ? notificationTarget(agentHost, 3162) // trap: our own
																									// engine ID
				: target(); // inform: agent's discovered engine ID

		ResponseEvent<Address> event = snmp.send(pdu, t);

		if (pduType == PDU.NOTIFICATION) {
			return "SNMPv3 Trap sent successfully!";
		}
		if (event != null && event.getResponse() != null) {
			return "SNMPv3 INFORM acknowledged by receiver.";
		}
		return "SNMPv3 INFORM timed out.";
	}

	private String formatSingleResult(ResponseEvent<Address> event) {
		if (event == null || event.getResponse() == null) {
			return "No response (timeout) - try /engine-id first if this is the first request to the agent";
		}
		PDU response = event.getResponse();
		if (response.getErrorStatus() != PDU.noError) {
			return "Error: " + response.getErrorStatusText();
		}
		System.out.println("PDU type:: " + PDU.getTypeString(event.getResponse().getType()));
		System.out.println("Response:: " + event.getResponse());
		VariableBinding vb = response.get(0);
		String oid = vb.getOid().toString();
		String oidName = mibService.resolveName(oid);
		String value = vb.getVariable().toString();

		return "OID : " + oid + " | OID Name : " + oidName + " | Value : " + value;
	}
	
	public String getNameOfOid(String oid) {
		System.out.println("RECEIVED OID for MIBSERVICE:: "+oid);
		System.out.println("Result from mibservice conversion:: "+mibService.resolveName(oid));
		return mibService.resolveName(oid);
	}
}
