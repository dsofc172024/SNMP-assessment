package com.example.entity;

public class TrapRequest {

    private String enterpriseOid;
    private String agentAddr;
    private int genericTrap;
    private int specificTrap;
    private String varOid;
    private String varValue;

    public String getEnterpriseOid() {
        return enterpriseOid;
    }

    public void setEnterpriseOid(String enterpriseOid) {
        this.enterpriseOid = enterpriseOid;
    }

    public String getAgentAddr() {
        return agentAddr;
    }

    public void setAgentAddr(String agentAddr) {
        this.agentAddr = agentAddr;
    }

    public int getGenericTrap() {
        return genericTrap;
    }

    public void setGenericTrap(int genericTrap) {
        this.genericTrap = genericTrap;
    }

    public int getSpecificTrap() {
        return specificTrap;
    }

    public void setSpecificTrap(int specificTrap) {
        this.specificTrap = specificTrap;
    }

    public String getVarOid() {
        return varOid;
    }

    public void setVarOid(String varOid) {
        this.varOid = varOid;
    }

    public String getVarValue() {
        return varValue;
    }

    public void setVarValue(String varValue) {
        this.varValue = varValue;
    }
}