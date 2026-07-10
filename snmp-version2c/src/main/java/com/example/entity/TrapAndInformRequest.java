package com.example.entity;

import java.util.List;

public class TrapAndInformRequest {

	// Notification OID (mandatory)
    private String trapOid;

    // sysUpTime.0 (TimeTicks)
    private long uptime;

    // Additional variable bindings
    private List<VarBind> varBinds;
    
    public String getTrapOid() {
        return trapOid;
    }

	public long getUptime() {
		return uptime;
	}

	public void setUptime(long uptime) {
		this.uptime = uptime;
	}

	public List<VarBind> getVarBinds() {
		return varBinds;
	}

	public void setVarBinds(List<VarBind> varBinds) {
		this.varBinds = varBinds;
	}

	public void setTrapOid(String trapOid) {
		this.trapOid = trapOid;
	}

   
}