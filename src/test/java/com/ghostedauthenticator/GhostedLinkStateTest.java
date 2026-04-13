package com.ghostedauthenticator;

import com.google.gson.Gson;
import com.ghostedauthenticator.model.PairingStatusResponse;
import com.ghostedauthenticator.model.StartPairingRequest;
import com.ghostedauthenticator.model.StartPairingResponse;
import org.junit.Assert;
import org.junit.Test;

public class GhostedLinkStateTest
{
	private final Gson gson = new Gson();

	@Test
	public void serializesAccountHashAsStringInTheStartRequest()
	{
		StartPairingRequest request = new StartPairingRequest(
			"1234567890123456789",
			"GhostedRSN",
			"Ghosted Main",
			"0.1.0"
		);

		String json = gson.toJson(request);

		Assert.assertTrue(json.contains("\"accountHash\":\"1234567890123456789\""));
		Assert.assertTrue(json.contains("\"username\":\"GhostedRSN\""));
	}

	@Test
	public void transitionsIntoAwaitingBrowserStateFromThePairingResponse()
	{
		GhostedLinkState state = GhostedLinkState.forAccount("123", "GhostedRSN", "Ghosted Main").beginPairing();
		StartPairingResponse response = gson.fromJson(
			"{\"pairingId\":\"pair-1\",\"userCode\":\"ABCD-EFGH\",\"verificationUrl\":\"https://ghosted.smirkhub.com/runelite/link?code=ABCD-EFGH\",\"pollToken\":\"poll-1\",\"pollAfterSeconds\":5,\"expiresAt\":\"2026-04-13T19:30:00Z\"}",
			StartPairingResponse.class
		);

		GhostedLinkState next = state.fromStartResponse(response);

		Assert.assertEquals(GhostedLinkState.Stage.AWAITING_BROWSER, next.getStage());
		Assert.assertEquals("ABCD-EFGH", next.getUserCode());
		Assert.assertEquals("poll-1", next.getPollToken());
		Assert.assertTrue(next.canCopyCode());
		Assert.assertTrue(next.canOpenBrowser());
		Assert.assertTrue(next.canRefresh());
	}

	@Test
	public void alreadyLinkedStartResponsesSkipPollingAndSetTheLinkedState()
	{
		GhostedLinkState state = GhostedLinkState.forAccount("123", "GhostedRSN", "Ghosted Main").beginPairing();
		StartPairingResponse response = gson.fromJson(
			"{\"status\":\"already_linked\",\"link\":{\"linked\":true,\"accountHash\":\"123\",\"username\":\"GhostedRSN\",\"linkedAt\":\"2026-04-13T19:05:00Z\",\"lastVerifiedAt\":\"2026-04-13T19:05:00Z\"}}",
			StartPairingResponse.class
		);

		GhostedLinkState next = state.fromStartResponse(response);

		Assert.assertEquals(GhostedLinkState.Stage.LINKED, next.getStage());
		Assert.assertFalse(next.canRefresh());
		Assert.assertEquals("GhostedRSN", next.getLinkedAccount().getUsername());
	}

	@Test
	public void approvedAndExpiredStatusesCancelFurtherPolling()
	{
		GhostedLinkState waiting = GhostedLinkState.forAccount("123", "GhostedRSN", "Ghosted Main")
			.beginPairing()
			.fromStartResponse(gson.fromJson(
				"{\"pairingId\":\"pair-1\",\"userCode\":\"ABCD-EFGH\",\"verificationUrl\":\"https://ghosted.smirkhub.com/runelite/link?code=ABCD-EFGH\",\"pollToken\":\"poll-1\",\"pollAfterSeconds\":5,\"expiresAt\":\"2026-04-13T19:30:00Z\"}",
				StartPairingResponse.class
			));

		PairingStatusResponse approved = gson.fromJson(
			"{\"status\":\"approved\",\"link\":{\"accountHash\":\"123\",\"username\":\"GhostedRSN\",\"linkedAt\":\"2026-04-13T19:05:00Z\",\"womLinked\":true}}",
			PairingStatusResponse.class
		);
		PairingStatusResponse expired = gson.fromJson(
			"{\"status\":\"expired\",\"expiresAt\":\"2026-04-13T19:30:00Z\"}",
			PairingStatusResponse.class
		);

		GhostedLinkState approvedState = waiting.applyStatus(approved);
		GhostedLinkState expiredState = waiting.applyStatus(expired);

		Assert.assertEquals(GhostedLinkState.Stage.LINKED, approvedState.getStage());
		Assert.assertFalse(approvedState.canRefresh());
		Assert.assertEquals(GhostedLinkState.Stage.EXPIRED, expiredState.getStage());
		Assert.assertFalse(expiredState.canRefresh());
	}

	@Test
	public void accountChangesResetThePairingState()
	{
		GhostedLinkState waiting = GhostedLinkState.forAccount("123", "GhostedRSN", "Ghosted Main")
			.beginPairing()
			.fromStartResponse(gson.fromJson(
				"{\"pairingId\":\"pair-1\",\"userCode\":\"ABCD-EFGH\",\"verificationUrl\":\"https://ghosted.smirkhub.com/runelite/link?code=ABCD-EFGH\",\"pollToken\":\"poll-1\",\"pollAfterSeconds\":5,\"expiresAt\":\"2026-04-13T19:30:00Z\"}",
				StartPairingResponse.class
			));

		GhostedLinkState reset = waiting.withAccount("456", "AltGhost", "Alt Launcher");

		Assert.assertEquals(GhostedLinkState.Stage.IDLE, reset.getStage());
		Assert.assertEquals("456", reset.getAccountHash());
		Assert.assertEquals("AltGhost", reset.getUsername());
		Assert.assertFalse(reset.canRefresh());
		Assert.assertFalse(reset.canCopyCode());
	}

	@Test
	public void accountHashesUseMinusOneAsTheOnlyLoggedOutSentinel()
	{
		Assert.assertFalse(GhostedAuthenticatorPlugin.hasResolvedAccountHash(-1L));
		Assert.assertTrue(GhostedAuthenticatorPlugin.hasResolvedAccountHash(0L));
		Assert.assertTrue(GhostedAuthenticatorPlugin.hasResolvedAccountHash(-42L));
		Assert.assertTrue(GhostedAuthenticatorPlugin.hasResolvedAccountHash(42L));
	}

	@Test
	public void startLinkRemainsDisabledUntilCharacterNameIsResolved()
	{
		GhostedLinkState waitingForName = GhostedLinkState.forAccount("123", null, "Ghosted Main");

		Assert.assertEquals(GhostedLinkState.Stage.IDLE, waitingForName.getStage());
		Assert.assertEquals("Resolving character name", waitingForName.getStatusTitle());
		Assert.assertFalse(waitingForName.canStartLink());
		Assert.assertTrue(waitingForName.getDetail().contains("Wait a moment for your character name"));
	}

	@Test
	public void resolvingTheCharacterNameRefreshesTheIdlePanelState()
	{
		GhostedLinkState waitingForName = GhostedLinkState.forAccount("123", null, "Ghosted Main");

		GhostedLinkState ready = waitingForName.withAccount("123", "GhostedRSN", "Ghosted Main");

		Assert.assertEquals(GhostedLinkState.Stage.IDLE, ready.getStage());
		Assert.assertEquals("Ready to link", ready.getStatusTitle());
		Assert.assertTrue(ready.canStartLink());
		Assert.assertTrue(ready.getDetail().contains("Use Link Current Account"));
	}
}
