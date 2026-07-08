package com.example.entity;

public class TrapAndInformRequest {

    private String trapOid;
    private String varOid;
    private String varValue;

    public String getTrapOid() {
        return trapOid;
    }

    public void setTrapOid(String trapOid) {
        this.trapOid = trapOid;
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