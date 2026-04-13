package com.ghostedauthenticator.model;

public class RuneliteLinkStatus
{
	private boolean linked;
	private String accountHash;
	private String username;
	private String launcherDisplayName;
	private String pluginVersion;
	private String linkedAt;
	private String lastVerifiedAt;
	private String lastSeenAt;

	public boolean isLinked()
	{
		return linked;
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

	public String getLinkedAt()
	{
		return linkedAt;
	}

	public String getLastVerifiedAt()
	{
		return lastVerifiedAt;
	}

	public String getLastSeenAt()
	{
		return lastSeenAt;
	}
}
