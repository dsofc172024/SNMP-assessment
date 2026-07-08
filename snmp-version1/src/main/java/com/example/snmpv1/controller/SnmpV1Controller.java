package com.example.snmpv1.controller;

import com.example.snmpv1.service.SnmpV1Service;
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
    public String get(@RequestParam(defaultValue = "1.3.6.1.2.1.1.1.0") String oid) throws Exception {
        return snmpV1Service.get(oid);
    }

    @GetMapping("/getnext")
    public String getNext(@RequestParam(defaultValue = "1.3.6.1.2.1.1.2.0") String oid) throws Exception {
        return snmpV1Service.getNext(oid);
    }

    
    @GetMapping("/walk")
    public List<String> walk(@RequestParam(defaultValue = "1.3.6.1.2.1.1") String oid) throws Exception {
        return snmpV1Service.walk(oid);
    }

    @PostMapping("/set")
    public String set(@RequestParam String oid, @RequestParam String value) throws Exception {
        return snmpV1Service.set(oid, value);
    }

    @PostMapping("/trap")
    public String sendTrap(@RequestParam(defaultValue = "1.3.6.1.4.1.8072.2.3.0.1") String enterpriseOid,
                            @RequestParam(defaultValue = "127.0.0.1") String agentAddr,
                            @RequestParam(defaultValue = "6") int genericTrap,
                            @RequestParam(defaultValue = "1") int specificTrap,
                            @RequestParam(defaultValue = "1.3.6.1.2.1.1.3.0") String varOid,
                            @RequestParam(defaultValue = "High CPU usage") String varValue) throws Exception {
        return snmpV1Service.sendTrap(enterpriseOid, agentAddr, genericTrap, specificTrap, varOid, varValue);
    }
}
