//package com.example.snmpv3.config;
//
//import org.snmp4j.Snmp;
//import org.snmp4j.mp.MPv3;
//import org.snmp4j.security.*;
//import org.snmp4j.smi.OID;
//import org.snmp4j.smi.OctetString;
//import org.snmp4j.transport.DefaultUdpTransportMapping;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.io.IOException;
//
//@Configuration
//public class SnmpV3SessionConfig {
//
//    @Value("${snmp.v3.username}")
//    private String username;
//
//    @Value("${snmp.v3.auth-protocol}")
//    private String authProtocol;
//
//    @Value("${snmp.v3.auth-passphrase}")
//    private String authPassphrase;
//
//    @Value("${snmp.v3.priv-protocol}")
//    private String privProtocol;
//
//    @Value("${snmp.v3.priv-passphrase}")
//    private String privPassphrase;
//    
//    @Value("${snmp.v3.security-level}")
//    private String securityLevel;
//
//    @Bean(destroyMethod = "close")
//    public Snmp snmpSession() throws IOException {
//        
//    	//create or retrieve singleton registry
//        SecurityProtocols securityProtocols =
//                SecurityProtocols.getInstance();
//
//        securityProtocols.addDefaultProtocols();
//        securityProtocols.addAuthenticationProtocol(new AuthMD5());
//        securityProtocols.addAuthenticationProtocol(new AuthSHA());
//
//        USM usm = new USM(SecurityProtocols.getInstance(),
//                new OctetString(MPv3.createLocalEngineID()), 0);
//        SecurityModels.getInstance().addSecurityModel(usm);
//
//        DefaultUdpTransportMapping transport = new DefaultUdpTransportMapping();
//        Snmp snmp = new Snmp(transport);
//        
//        //added
//        snmp.getMessageDispatcher()
//        .addMessageProcessingModel(new MPv3(usm));
//
//        transport.listen();
//        
//        
//        UsmUser user  = createUsmUser();
//        snmp.getUSM().addUser(new OctetString(username),
//                user);
//        System.out.println("USM created:: "+user);
//
//        return snmp;
//    }
//
//    private OID resolveAuthOid(String protocol) {
//        return switch (protocol.toUpperCase()) {
//            case "MD5" -> AuthMD5.ID;
//            case "SHA", "SHA1" -> AuthSHA.ID;
//            case "SHA256" -> AuthHMAC192SHA256.ID;
//            case "SHA512" -> AuthHMAC384SHA512.ID;
//            default -> throw new IllegalArgumentException("Unsupported auth protocol: " + protocol);
//        };
//    }
//
//    private OID resolvePrivOid(String protocol) {
//        return switch (protocol.toUpperCase()) {
//            case "DES" -> PrivDES.ID;
//            case "3DES", "DES3" -> Priv3DES.ID;
//            case "AES128", "AES" -> PrivAES128.ID;
//            case "AES192" -> PrivAES192.ID;
//            case "AES256" -> PrivAES256.ID;
//            default -> throw new IllegalArgumentException("Unsupported priv protocol: " + protocol);
//        };
//    }
//    
//    private UsmUser createUsmUser() {
//
//        return switch (securityLevel.toLowerCase()) {
//
//            case "noauthnopriv" ->
//                    new UsmUser(
//                            new OctetString(username),
//                            null,
//                            null,
//                            null,
//                            null);
//
//            case "authnopriv" ->
//                    new UsmUser(
//                            new OctetString(username),
//                            resolveAuthOid(authProtocol),
//                            new OctetString(authPassphrase),
//                            null,
//                            null);
//
//            case "authpriv" ->
//                    new UsmUser(
//                            new OctetString(username),
//                            resolveAuthOid(authProtocol),
//                            new OctetString(authPassphrase),
//                            resolvePrivOid(privProtocol),
//                            new OctetString(privPassphrase));
//
//            default ->
//                    throw new IllegalArgumentException(
//                            "Unsupported security level: " + securityLevel);
//        };
//    }
//}
