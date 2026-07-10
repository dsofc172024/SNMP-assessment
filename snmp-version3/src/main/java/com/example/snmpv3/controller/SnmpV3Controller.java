package com.example.snmpv3.controller;

import com.example.entity.TrapAndInformRequest;
import com.example.snmpv3.service.SnmpV3Service;

import org.snmp4j.PDU;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/snmp/v3")
public class SnmpV3Controller {

    private final SnmpV3Service snmpV3Service;

    public SnmpV3Controller(SnmpV3Service snmpV3Service) {
        this.snmpV3Service = snmpV3Service;
    }

    @GetMapping("/engine-id")
    public String discoverEngineId() throws Exception {
        return snmpV3Service.discoverEngineId();
    }

    @GetMapping("/get")
    public String get(@RequestParam String oid) throws Exception {
        return snmpV3Service.getOrGetNext(oid, PDU.GET);
    }

    @GetMapping("/getnext")
    public String getNext(@RequestParam String oid) throws Exception {
        return snmpV3Service.getOrGetNext(oid, PDU.GETNEXT);
    }

    @GetMapping("/getbulk")
    public List<String> getBulk(@RequestParam List<String> oid,
                                 @RequestParam int nonRepeaters,
                                 @RequestParam int maxRepetitions) throws Exception {
        return snmpV3Service.getBulk(oid, nonRepeaters, maxRepetitions);
    }

    @GetMapping("/walk")
    public List<String> walk(@RequestParam String oid) throws Exception {
        return snmpV3Service.walk(oid);
    }

    @PostMapping("/set")
    public String set(@RequestParam String oid, @RequestParam String value) throws Exception {
        return snmpV3Service.set(oid, value);
    }

    @PostMapping("/trap")
    public String sendTrap(@RequestBody TrapAndInformRequest request) throws Exception {
        return snmpV3Service.sendTrapOrInform(request, PDU.NOTIFICATION);
    }

    @PostMapping("/inform")
    public String sendInform(@RequestBody TrapAndInformRequest request) throws Exception {
        return snmpV3Service.sendTrapOrInform(request, PDU.INFORM);
    }
}
