package com.example.snmpv2c.controller;

import com.example.entity.TrapAndInformRequest;
import com.example.snmpv2c.service.SnmpV2cService;

import org.snmp4j.PDU;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/snmp/v2c")
public class SnmpV2cController {

    private final SnmpV2cService snmpService;

    public SnmpV2cController(SnmpV2cService snmpV2cService) {
        this.snmpService = snmpV2cService;
    }

    @GetMapping("/get")
    public String get(@RequestParam String oid) throws Exception {
        return snmpService.getOrGetNext(oid,PDU.GET);
    }

    @GetMapping("/getnext")
    public String getNext(@RequestParam String oid) throws Exception {
        return snmpService.getOrGetNext(oid, PDU.GETNEXT);
    }
    

    @GetMapping("/walk")
    public List<String> walk(@RequestParam String oid) throws Exception {
        return snmpService.walk(oid);
    }

    @GetMapping("/getbulk")
    public List<String> getBulk(@RequestParam List<String> oid,
                                 @RequestParam int nonRepeaters,
                                 @RequestParam int maxRepetitions) throws Exception {
        return snmpService.getBulk(oid, nonRepeaters, maxRepetitions);
    }


    @PostMapping("/set")
    public String set(@RequestParam String oid, @RequestParam String value) throws Exception {
        return snmpService.set(oid, value);
    }

    @PostMapping("/trap")
    public String sendTrap(@RequestBody TrapAndInformRequest request) throws Exception {
        return snmpService.sendTrapOrInform(request, "TRAP");
    }

    @PostMapping("/inform")
    public String sendInform(@RequestBody TrapAndInformRequest request) throws Exception {
        return snmpService.sendTrapOrInform(request, "INFORM");
    }
}
