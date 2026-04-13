package com.ghostedauthenticator.model;

public final class StartPairingRequest
{
	private final String accountHash;
	private final String username;
	private final String launcherDisplayName;
	private final String pluginVersion;

	public StartPairingRequest(String accountHash, String username, String launcherDisplayName, String pluginVersion)
	{
		this.accountHash = accountHash;
		this.username = username;
		this.launcherDisplayName = launcherDisplayName;
		this.pluginVersion = pluginVersion;
	}

	public String getAccountHash()
	{
		return accountHash;
	}

	public String getUsername()
	{
		return username;
	}

	public String getLauncherDisplayName()
	{
		return launcherDisplayName;
	}

	public String getPluginVersion()
	{
		return pluginVersion;
	}
}
