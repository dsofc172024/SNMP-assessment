package com.example.entity;

public class OidInfo {

    private String oid;
    private String name;
    private String definitionType;
    private String syntax;
    private String description;

    public OidInfo() {
    }

    public OidInfo(String oid,
                   String name,
                   String definitionType,
                   String syntax,
                   String description) {

        this.oid = oid;
        this.name = name;
        this.definitionType = definitionType;
        this.syntax = syntax;
        this.description = description;
    }

    public String getOid() {
        return oid;
    }

    public void setOid(String oid) {
        this.oid = oid;
    }

    public String getName() {
        return name;
    }

    public String getDefinitionType() {
        return definitionType;
    }

    public String getSyntax() {
        return syntax;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return "OidInfo{" +
                "oid='" + oid + '\'' +
                ", name='" + name + '\'' +
                ", syntax='" + syntax + '\'' +
                '}';
    }
}