package com.ghostedauthenticator;

import com.ghostedauthenticator.model.PairingLinkSummary;
import com.ghostedauthenticator.model.PairingStatusResponse;
import com.ghostedauthenticator.model.RuneliteLinkStatus;
import com.ghostedauthenticator.model.StartPairingResponse;

import java.util.Objects;

final class GhostedLinkState
{
	enum Stage
	{
		IDLE,
		PAIRING,
		AWAITING_BROWSER,
		LINKED,
		EXPIRED,
		CONFLICT,
		ERROR
	}

	private final Stage stage;
	private final String accountHash;
	private final String username;
	private final String launcherDisplayName;
	private final String detail;
	private final String userCode;
	private final String verificationUrl;
	private final String pollToken;
	private final int pollAfterSeconds;
	private final RuneliteLinkStatus linkedAccount;

	private GhostedLinkState(
		Stage stage,
		String accountHash,
		String username,
		String launcherDisplayName,
		String detail,
		String userCode,
		String verificationUrl,
		String pollToken,
		int pollAfterSeconds,
		RuneliteLinkStatus linkedAccount)
	{
		this.stage = stage;
		this.accountHash = accountHash;
		this.username = username;
		this.launcherDisplayName = launcherDisplayName;
		this.detail = detail;
		this.userCode = userCode;
		this.verificationUrl = verificationUrl;
		this.pollToken = pollToken;
		this.pollAfterSeconds = pollAfterSeconds;
		this.linkedAccount = linkedAccount;
	}

	static GhostedLinkState forAccount(String accountHash, String username, String launcherDisplayName)
	{
		String detail;
		if (accountHash == null || accountHash.isEmpty())
		{
			detail = "Log into Old School RuneScape before you try to link this account.";
		}
		else if (username == null || username.isEmpty())
		{
			detail = "RuneLite found your logged-in account. Wait a moment for your character name before you start linking.";
		}
		else
		{
			detail = "Use Link Current Account to start the Ghosted browser pairing flow.";
		}

		return new GhostedLinkState(
			Stage.IDLE,
			accountHash,
			username,
			launcherDisplayName,
			detail,
			null,
			null,
			null,
			0,
			null
		);
	}

	GhostedLinkState withAccount(String nextAccountHash, String nextUsername, String nextLauncherDisplayName)
	{
		if (!Objects.equals(accountHash, nextAccountHash) || stage == Stage.IDLE)
		{
			return forAccount(nextAccountHash, nextUsername, nextLauncherDisplayName);
		}

		return new GhostedLinkState(
			stage,
			nextAccountHash,
			nextUsername,
			nextLauncherDisplayName,
			detail,
			userCode,
			verificationUrl,
			pollToken,
			pollAfterSeconds,
			linkedAccount
		);
	}

	GhostedLinkState beginPairing()
	{
		return new GhostedLinkState(
			Stage.PAIRING,
			accountHash,
			username,
			launcherDisplayName,
			"Contacting Ghosted and creating a short-lived pairing code...",
			null,
			null,
			null,
			0,
			null
		);
	}

	GhostedLinkState fromStartResponse(StartPairingResponse response)
	{
		if (response != null && response.isAlreadyLinked())
		{
			return linked(
				response.getLink(),
				"This RuneLite account is already linked to Ghosted."
			);
		}

		return new GhostedLinkState(
			Stage.AWAITING_BROWSER,
			accountHash,
			username,
			launcherDisplayName,
			"Open the verification page, sign into Ghosted with Discord, and approve the pairing code shown below.",
			response == null ? null : response.getUserCode(),
			response == null ? null : response.getVerificationUrl(),
			response == null ? null : response.getPollToken(),
			response == null ? 0 : Math.max(0, response.getPollAfterSeconds()),
			null
		);
	}

	GhostedLinkState applyStatus(PairingStatusResponse response)
	{
		if (response == null || response.getStatus() == null)
		{
			return error("Ghosted returned an unreadable pairing status.");
		}

		if (response.isPending())
		{
			return new GhostedLinkState(
				Stage.AWAITING_BROWSER,
				accountHash,
				username,
				launcherDisplayName,
				"Still waiting for browser approval from Ghosted.",
				userCode,
				verificationUrl,
				pollToken,
				pollAfterSeconds,
				null
			);
		}

		if (response.isApproved())
		{
			PairingLinkSummary summary = response.getLink();
			RuneliteLinkStatus linked = new RuneliteLinkStatusAdapter(summary);
			return linked(
				linked,
				"Ghosted confirmed the link. Your OSRS identity is now plugin verified."
			);
		}

		if (response.isExpired())
		{
			return new GhostedLinkState(
				Stage.EXPIRED,
				accountHash,
				username,
				launcherDisplayName,
				"This pairing expired. Start a fresh link request from the plugin.",
				null,
				null,
				null,
				0,
				null
			);
		}

		if (response.isConflict())
		{
			return new GhostedLinkState(
				Stage.CONFLICT,
				accountHash,
				username,
				launcherDisplayName,
				"Ghosted reports that this RuneLite account is already linked to a different user.",
				null,
				null,
				null,
				0,
				null
			);
		}

		if (response.isDenied())
		{
			return error("Ghosted denied the pairing. Check that the requested RSN is still in the configured Ghosted Wise Old Man group.");
		}

		return error("Ghosted returned an unknown pairing status: " + response.getStatus());
	}

	GhostedLinkState linked(RuneliteLinkStatus link, String nextDetail)
	{
		return new GhostedLinkState(
			Stage.LINKED,
			accountHash,
			username,
			launcherDisplayName,
			nextDetail,
			null,
			null,
			null,
			0,
			link
		);
	}

	GhostedLinkState error(String nextDetail)
	{
		return new GhostedLinkState(
			Stage.ERROR,
			accountHash,
			username,
			launcherDisplayName,
			nextDetail,
			null,
			null,
			null,
			0,
			null
		);
	}

	Stage getStage()
	{
		return stage;
	}

	String getAccountHash()
	{
		return accountHash;
	}

	String getUsername()
	{
		return username;
	}

	String getLauncherDisplayName()
	{
		return launcherDisplayName;
	}

	String getDetail()
	{
		return detail;
	}

	String getUserCode()
	{
		return userCode;
	}

	String getVerificationUrl()
	{
		return verificationUrl;
	}

	String getPollToken()
	{
		return pollToken;
	}

	int getPollAfterSeconds()
	{
		return pollAfterSeconds;
	}

	RuneliteLinkStatus getLinkedAccount()
	{
		return linkedAccount;
	}

	boolean canStartLink()
	{
		return accountHash != null
			&& !accountHash.isEmpty()
			&& username != null
			&& !username.isEmpty()
			&& stage != Stage.PAIRING
			&& stage != Stage.AWAITING_BROWSER;
	}

	boolean canOpenBrowser()
	{
		return verificationUrl != null && !verificationUrl.isEmpty();
	}

	boolean canCopyCode()
	{
		return userCode != null && !userCode.isEmpty();
	}

	boolean canRefresh()
	{
		return pollToken != null && !pollToken.isEmpty() && stage == Stage.AWAITING_BROWSER;
	}

	String getStatusTitle()
	{
		switch (stage)
		{
			case PAIRING:
				return "Starting pairing";
			case AWAITING_BROWSER:
				return "Awaiting browser approval";
			case LINKED:
				return "Linked to Ghosted";
			case EXPIRED:
				return "Pairing expired";
			case CONFLICT:
				return "Link conflict";
			case ERROR:
				return "Link error";
			case IDLE:
			default:
				if (accountHash == null || accountHash.isEmpty())
				{
					return "No logged-in OSRS account";
				}

				return username == null || username.isEmpty()
					? "Resolving character name"
					: "Ready to link";
		}
	}

	private static final class RuneliteLinkStatusAdapter extends RuneliteLinkStatus
	{
		private final PairingLinkSummary summary;

		private RuneliteLinkStatusAdapter(PairingLinkSummary summary)
		{
			this.summary = summary;
		}

		@Override
		public boolean isLinked()
		{
			return true;
		}

		@Override
		public String getAccountHash()
		{
			return summary == null ? null : summary.getAccountHash();
		}

		@Override
		public String getUsername()
		{
			return summary == null ? null : summary.getUsername();
		}

		@Override
		public String getLinkedAt()
		{
			return summary == null ? null : summary.getLinkedAt();
		}

		@Override
		public String getLastVerifiedAt()
		{
			return summary == null ? null : summary.getLinkedAt();
		}
	}
}
