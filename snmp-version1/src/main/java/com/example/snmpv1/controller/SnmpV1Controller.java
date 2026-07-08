package com.example.snmpv1.controller;

import com.example.entity.TrapRequest;
import com.example.snmpv1.service.SnmpV1Service;

import org.snmp4j.PDU;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/snmp/v1")
public class SnmpV1Controller {

	private final SnmpV1Service snmpV1Service;

	public SnmpV1Controller(SnmpV1Service snmpV1Service) {
		this.snmpV1Service = snmpV1Service;
	}

	@GetMapping("/get")
	public String get(@RequestParam String oid) throws Exception {
		return snmpV1Service.getOrGetNext(oid, PDU.GET);
	}

	@GetMapping("/getnext")
	public String getNext(@RequestParam String oid) throws Exception {
		return snmpV1Service.getOrGetNext(oid, PDU.GETNEXT);
	}

	@GetMapping("/walk")
	public List<String> walk(@RequestParam String oid) throws Exception {
		return snmpV1Service.walk(oid);
	}

	@PostMapping("/set")
	public String set(@RequestParam String oid, @RequestParam String value) throws Exception {
		return snmpV1Service.set(oid, value);
	}

	@PostMapping("/trap")
	public String sendTrap(@RequestBody TrapRequest request ) throws Exception {
		return snmpV1Service.sendTrap(request);
	}
}
