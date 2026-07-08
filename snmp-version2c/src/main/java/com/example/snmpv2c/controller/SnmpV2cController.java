package com.example.snmpv2c.controller;

import com.example.snmpv2c.service.SnmpV2cService;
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
    public String get(@RequestParam(defaultValue = "1.3.6.1.2.1.1.1.0") String oid) throws Exception {
        return snmpService.get(oid);
    }

    @GetMapping("/getnext")
    public String getNext(@RequestParam(defaultValue = "1.3.6.1.2.1.1.5.0") String oid) throws Exception {
        return snmpService.getNext(oid);
    }
    

    @GetMapping("/walk")
    public List<String> walk(@RequestParam(defaultValue = "1.3.6.1.2.1.1.1.0") String oid) throws Exception {
        return snmpService.walk(oid);
    }

    @GetMapping("/getbulk")
    public List<String> getBulk(@RequestParam(defaultValue = "1.3.6.1.2.1.1.1.0") String oid,
                                 @RequestParam(defaultValue = "0") int nonRepeaters,
                                 @RequestParam(defaultValue = "5") int maxRepetitions) throws Exception {
        return snmpService.getBulk(oid, nonRepeaters, maxRepetitions);
    }


    @PostMapping("/set")
    public String set(@RequestParam String oid, @RequestParam String value) throws Exception {
        return snmpService.set(oid, value);
    }

    @PostMapping("/trap")
    public String sendTrap(@RequestParam(defaultValue = "1.3.6.1.6.3.1.1.5.3") String trapOid,
                            @RequestParam(defaultValue = "1.3.6.1.2.1.1.5.0") String varOid,
                            @RequestParam(defaultValue = "High CPU usage") String varValue) throws Exception {
        return snmpService.sendTrap(trapOid, varOid, varValue);
    }

    @PostMapping("/inform")
    public String sendInform(@RequestParam(defaultValue = "1.3.6.1.6.3.1.1.5.3") String trapOid,
                              @RequestParam(defaultValue = "1.3.6.1.2.1.1.5.0") String varOid,
                              @RequestParam(defaultValue = "High CPU usage") String varValue) throws Exception {
        return snmpService.sendInform(trapOid, varOid, varValue);
    }
}
