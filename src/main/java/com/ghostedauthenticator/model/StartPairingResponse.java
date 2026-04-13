package com.ghostedauthenticator.model;

public final class StartPairingResponse
{
	private String status;
	private String pairingId;
	private String userCode;
	private String verificationUrl;
	private String pollToken;
	private int pollAfterSeconds;
	private String expiresAt;
	private RuneliteLinkStatus link;

	public boolean isAlreadyLinked()
	{
		return "already_linked".equalsIgnoreCase(status);
	}

	public String getStatus()
	{
		return status;
	}

	public String getPairingId()
	{
		return pairingId;
	}

	public String getUserCode()
	{
		return userCode;
	}

	public String getVerificationUrl()
	{
		return verificationUrl;
	}

	public String getPollToken()
	{
		return pollToken;
	}

	public int getPollAfterSeconds()
	{
		return pollAfterSeconds;
	}

	public String getExpiresAt()
	{
		return expiresAt;
	}

	public RuneliteLinkStatus getLink()
	{
		return link;
	}
}
