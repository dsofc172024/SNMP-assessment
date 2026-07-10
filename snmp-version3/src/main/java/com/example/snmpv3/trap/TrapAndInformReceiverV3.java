package com.example.snmpv3.trap;

import jakarta.annotation.PostConstruct;
import org.snmp4j.*;
import org.snmp4j.smi.UdpAddress;
import org.snmp4j.smi.VariableBinding;
import org.snmp4j.transport.DefaultUdpTransportMapping;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.snmpv3.service.MibService;

import java.io.IOException;

@Component
public class TrapAndInformReceiverV3 implements CommandResponder {
	
	private final Snmp snmp; // the SAME bean from SnmpV3SessionConfig
	
	private final MibService mibService;
	
	public TrapAndInformReceiverV3(MibService mibService, Snmp snmp) {
		this.snmp = snmp;
		this.mibService = mibService;
	}

    @Value("${snmp.trap.listen-port}")
    private int trapPort;

    @Value("${snmp.v3.username}")
    private String username;

    @Value("${snmp.v3.auth-passphrase}")
    private String authPassphrase;

    @Value("${snmp.v3.priv-passphrase}")
    private String privPassphrase;


    @PostConstruct
    public void start() throws IOException {
        DefaultUdpTransportMapping trapTransport =
                new DefaultUdpTransportMapping(new UdpAddress("0.0.0.0/" + trapPort));
        snmp.addTransportMapping(trapTransport);
        trapTransport.listen();

        snmp.addCommandResponder(this);
        System.out.println("Trap/Inform receiver listening on UDP..." + trapPort);
    }

    @Override
    public void processPdu(CommandResponderEvent event) {
        PDU pdu = event.getPDU();
        if (pdu == null) return;

        if (pdu.getType() == PDU.INFORM) {
        	System.out.println("INFORM received!");
			for (VariableBinding vb : pdu.getVariableBindings()) {
				String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
						+ " | Value: " + vb.getVariable();
				System.out.println(res);
			}
        	
        	PDU response = (PDU) pdu.clone();
            response.setErrorStatus(PDU.noError);
            response.setErrorIndex(0);
            response.setType(PDU.RESPONSE);
            try {
                event.getMessageDispatcher().returnResponsePdu(
                        event.getMessageProcessingModel(),
                        event.getSecurityModel(),
                        event.getSecurityName(),
                        event.getSecurityLevel(),
                        response,
                        event.getMaxSizeResponsePDU(),
                        event.getStateReference(),
                        new org.snmp4j.mp.StatusInformation());
            } catch (IOException e) {
                System.err.println("Failed to ack INFORM: " + e.getMessage());
            }
        } else {
        	System.out.println("TRAP received:");
            
            for (VariableBinding vb : pdu.getVariableBindings()) {
				String res = "Name: " + mibService.resolveName(vb.getOid().toString()) + " | OID: " + vb.getOid().toString()
						+ " | Value: " + vb.getVariable();
				System.out.println(res);
			}
        }
    }
}
