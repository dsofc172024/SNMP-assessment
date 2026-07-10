package com.example.snmpv2c.service;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import com.example.entity.OidInfo;

import net.percederberg.mibble.Mib;
import net.percederberg.mibble.MibLoader;
import net.percederberg.mibble.MibSymbol;
import net.percederberg.mibble.MibType;
import net.percederberg.mibble.MibValueSymbol;
import net.percederberg.mibble.snmp.SnmpNotificationType;
import net.percederberg.mibble.snmp.SnmpObjectType;
import net.percederberg.mibble.snmp.SnmpType;
import net.percederberg.mibble.value.ObjectIdentifierValue;

@Component
public class MibService {

	private final Map<String, OidInfo> oidMap = new HashMap<>();

	private final Map<String, OidInfo> nameMap = new HashMap<>();

	@PostConstruct
	public void init() throws Exception {

		loadMib("IF-MIB.txt");
		loadMib("SNMPv2-MIB.txt");

		System.out.println("---------------------------------------");
		System.out.println("Total OIDs Loaded : " + oidMap.size());
		System.out.println("---------------------------------------");
	}

	private void loadMib(String fileName) throws Exception {

		File mibFile = new File("src/main/resources/mib/" + fileName);

		if (!mibFile.exists()) {
			System.out.println(fileName + " not found.");
			return;
		}

		MibLoader loader = new MibLoader();

		Mib mib = loader.load(mibFile);

		for (MibSymbol symbol : mib.getAllSymbols()) {

			if (!(symbol instanceof MibValueSymbol)) {
				continue;
			}

			MibValueSymbol valueSymbol = (MibValueSymbol) symbol;

			ObjectIdentifierValue oidValue = valueSymbol.getOid();

			if (oidValue == null) {
				continue;
			}

			String oid = oidValue.toString();

			String name = symbol.getName();

			MibType mibType = valueSymbol.getType();

			String definitionType = mibType != null ? mibType.getName() : "";

			String syntax = "";

			String description = "";

			if (mibType instanceof SnmpObjectType) {

				SnmpObjectType objectType = (SnmpObjectType) mibType;

				description = objectType.getDescription();

				MibType syntaxType = objectType.getSyntax();

				if (syntaxType != null) {

					syntax = syntaxType.getName();

					if (syntaxType instanceof SnmpType) {
						syntax = ((SnmpType) syntaxType).getName();
					}
				}
			}

			else if (mibType instanceof SnmpNotificationType) {

				SnmpNotificationType notification = (SnmpNotificationType) mibType;

				description = notification.getDescription();

				syntax = "NOTIFICATION";
			}

			OidInfo info = new OidInfo(oid, name, definitionType, syntax, description);

			oidMap.put(oid, info);

			nameMap.put(name, info);
		}

		System.out.println(fileName + " loaded.");
	}

	public OidInfo getByOid(String oid) {

		return oidMap.get(oid);

	}

	public OidInfo getByName(String name) {

		return nameMap.get(name);

	}

	public String getName(String oid) {

		OidInfo info = oidMap.get(oid);

		return info == null ? null : info.getName();
	}

	public String getOid(String name) {

		OidInfo info = nameMap.get(name);

		return info == null ? null : info.getOid();
	}

	/**
	 * Converts:
	 *
	 * ifDescr
	 *
	 * ifDescr.2
	 *
	 * 1.3.6.1.2.1.2.2.1.2
	 *
	 * into numeric OID
	 */
	public String resolveOid(String input) {

		if (input == null) {
			return null;
		}

		input = input.trim();

		if (input.matches("\\d+(\\.\\d+)*")) {
			return input;
		}

		int dot = input.indexOf('.');

		if (dot == -1) {

			return getOid(input);
		}

		String base = input.substring(0, dot);

		String index = input.substring(dot + 1);

		String oid = getOid(base);

		if (oid == null) {
			return null;
		}

		return oid + "." + index;
	}

	/**
	 * Converts
	 *
	 * 1.3.6.1.2.1.2.2.1.2.2
	 *
	 * into
	 *
	 * ifDescr.2
	 */
	public String resolveName(String oid) {

		if (oidMap.containsKey(oid)) {

			return oidMap.get(oid).getName();
		}

		String bestMatch = null;

		int maxLength = -1;

		for (String key : oidMap.keySet()) {

			if (oid.startsWith(key + ".")) {

				if (key.length() > maxLength) {

					maxLength = key.length();

					bestMatch = key;
				}
			}
		}

		if (bestMatch == null) {

			return oid;
		}

		String suffix = oid.substring(bestMatch.length());

		return oidMap.get(bestMatch).getName() + suffix;
	}

	public Map<String, OidInfo> getOidMap() {

		return oidMap;
	}

	public Map<String, OidInfo> getNameMap() {

		return nameMap;
	}
}