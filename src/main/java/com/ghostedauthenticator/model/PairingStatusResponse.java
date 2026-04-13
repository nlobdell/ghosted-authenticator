package com.ghostedauthenticator.model;

public final class PairingStatusResponse
{
	private String status;
	private String expiresAt;
	private PairingLinkSummary link;

	public String getStatus()
	{
		return status;
	}

	public String getExpiresAt()
	{
		return expiresAt;
	}

	public PairingLinkSummary getLink()
	{
		return link;
	}

	public boolean isPending()
	{
		return "pending".equalsIgnoreCase(status);
	}

	public boolean isApproved()
	{
		return "approved".equalsIgnoreCase(status);
	}

	public boolean isExpired()
	{
		return "expired".equalsIgnoreCase(status);
	}

	public boolean isConflict()
	{
		return "conflict".equalsIgnoreCase(status);
	}

	public boolean isDenied()
	{
		return "denied".equalsIgnoreCase(status);
	}
}
