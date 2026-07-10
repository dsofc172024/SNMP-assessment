package com.example.snmpv2c.trap;

import jakarta.annotation.PostConstruct;
import org.snmp4j.CommandResponder;
import org.snmp4j.CommandResponderEvent;
import org.snmp4j.PDU;
import org.snmp4j.Snmp;
import org.snmp4j.mp.StatusInformation;
import org.snmp4j.smi.UdpAddress;
import org.snmp4j.smi.VariableBinding;
import org.snmp4j.transport.DefaultUdpTransportMapping;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.snmpv2c.service.MibService;

import java.io.IOException;

@Component
public class TrapAndInformReceiverV2c implements CommandResponder {

	private MibService mibService;

	public TrapAndInformReceiverV2c(MibService mibService) {
		this.mibService = mibService;
	}

	@Value("${snmp.trap.listen-port}")
	private int trapPort;

	@PostConstruct
	public void start() throws IOException {
		DefaultUdpTransportMapping transportMapping = new DefaultUdpTransportMapping(
				new UdpAddress("0.0.0.0/" + trapPort));
		Snmp snmp = new Snmp(transportMapping);
		snmp.addCommandResponder(this);
		transportMapping.listen();
		System.out.println("SNMPv2c Trap/Inform receiver listening on UDP " + trapPort);
	}

	@Override
	public void processPdu(CommandResponderEvent event) {
		PDU pdu = event.getPDU();
		if (pdu == null)
			return;

		if (pdu.getType() == PDU.INFORM) {
			System.out.println("INFORM received!");
			for (VariableBinding vb : pdu.getVariableBindings()) {
				String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
						+ " | Value: " + vb.getVariable();
				System.out.println(res);
			}

			// Build and send the acknowledgement response, creates a separate object
			PDU response = (PDU) pdu.clone();
			response.setErrorStatus(PDU.noError);
			response.setType(PDU.RESPONSE);
			try {
				event.getMessageDispatcher().returnResponsePdu(event.getMessageProcessingModel(),
						event.getSecurityModel(), event.getSecurityName(), event.getSecurityLevel(), response,
						event.getMaxSizeResponsePDU(), event.getStateReference(), new StatusInformation());
			} catch (IOException e) {
				System.err.println("SNMPv2c:: Failed to ack INFORM: " + e.getMessage());
			}
		} else {
			System.out.println("TRAP received!");

			for (VariableBinding vb : pdu.getVariableBindings()) {
				String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
						+ " | Value: " + vb.getVariable();
				System.out.println(res);
			}

		}
	}
}
