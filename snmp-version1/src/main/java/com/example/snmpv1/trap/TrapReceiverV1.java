package com.example.snmpv1.trap;

import jakarta.annotation.PostConstruct;
import org.snmp4j.CommandResponder;
import org.snmp4j.CommandResponderEvent;
import org.snmp4j.PDUv1;
import org.snmp4j.Snmp;
import org.snmp4j.smi.UdpAddress;
import org.snmp4j.smi.VariableBinding;
import org.snmp4j.transport.DefaultUdpTransportMapping;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class TrapReceiverV1 implements CommandResponder {

	@Value("${snmp.trap.listen-port}")
	private int trapPort;

	@PostConstruct
	public void start() throws IOException {
		DefaultUdpTransportMapping transportMapping = new DefaultUdpTransportMapping(
				new UdpAddress("0.0.0.0/" + trapPort));
		Snmp snmp = new Snmp(transportMapping);
		snmp.addCommandResponder(this);
		transportMapping.listen();
		System.out.println("Trap Receiver is listening on port..." + trapPort);
	}

	@Override
	public void processPdu(CommandResponderEvent event) {

		System.out.println("Trap received...");

		PDUv1 trap = (PDUv1) event.getPDU();

		//indicates the source UDP port
		System.out.println("Source     : " + event.getPeerAddress());
		System.out.println("Enterprise : " + trap.getEnterprise());
		System.out.println("Generic    : " + trap.getGenericTrap());
		System.out.println("Specific   : " + trap.getSpecificTrap());
		System.out.println("Agent      : " + trap.getAgentAddress());
		System.out.println("Timestamp  : " + trap.getTimestamp());

		if (trap.getVariableBindings() != null) {
			for (VariableBinding vb : trap.getVariableBindings()) {
				System.out.println("Variable Binding    : " + vb.getOid() + " = " + vb.getVariable());
			}
		}

	}
}
