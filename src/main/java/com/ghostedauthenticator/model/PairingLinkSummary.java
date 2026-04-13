package com.ghostedauthenticator.model;

public final class PairingLinkSummary
{
	private String accountHash;
	private String username;
	private String linkedAt;
	private boolean womLinked;

	public String getAccountHash()
	{
		return accountHash;
	}

	public String getUsername()
	{
		return username;
	}

	public String getLinkedAt()
	{
		return linkedAt;
	}

	public boolean isWomLinked()
	{
		return womLinked;
	}
}
