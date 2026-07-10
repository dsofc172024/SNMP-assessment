package com.example.entity;

import java.util.List;

public class TrapAndInformRequest {
	private String trapOid;
	private long timeStamp;
	private List<VarBind> varBind;

	public String getTrapOid() {
		return trapOid;
	}

	public void setTrapOid(String trapOid) {
		this.trapOid = trapOid;
	}

	public long getTimeStamp() {
		return timeStamp;
	}

	public void setTimeStamp(long timeStamp) {
		this.timeStamp = timeStamp;
	}

	public List<VarBind> getVarBind() {
		return varBind;
	}

	public void setVarBind(List<VarBind> varBind) {
		this.varBind = varBind;
	}

	@Override
	public String toString() {
		return "TrapAndInformRequest [trapOid=" + trapOid + ", timeStamp=" + timeStamp + ", varBind=" + varBind + "]";
	}
	
	

}
