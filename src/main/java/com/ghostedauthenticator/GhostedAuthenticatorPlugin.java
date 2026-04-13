package com.ghostedauthenticator;

import com.google.inject.Provides;
import com.ghostedauthenticator.model.PairingStatusResponse;
import com.ghostedauthenticator.model.RuneliteLinkStatus;
import com.ghostedauthenticator.model.StartPairingRequest;
import com.ghostedauthenticator.model.StartPairingResponse;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@PluginDescriptor(
	name = "Ghosted Authenticator",
	description = "Link your current RuneLite account to Ghosted with a browser pairing flow",
	tags = {"ghosted", "auth", "account", "verification"}
)
public class GhostedAuthenticatorPlugin extends Plugin
{
	private static final Logger LOG = LoggerFactory.getLogger(GhostedAuthenticatorPlugin.class);
	private static final String PLUGIN_VERSION = "0.1.0";

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ScheduledExecutorService scheduler;

	@Inject
	private GhostedAuthenticatorConfig config;

	@Inject
	private GhostedApiClient apiClient;

	private GhostedAuthenticatorPanel panel;
	private NavigationButton navigationButton;
	private volatile GhostedLinkState linkState = GhostedLinkState.forAccount(null, null, null);
	private volatile ScheduledFuture<?> pollFuture;
	private volatile String currentAccountHash;

	@Provides
	GhostedAuthenticatorConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(GhostedAuthenticatorConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new GhostedAuthenticatorPanel(
			this::startLinkFromPanel,
			this::openVerificationPage,
			this::copyPairingCode,
			this::refreshFromPanel
		);

		navigationButton = NavigationButton.builder()
			.tooltip("Ghosted Authenticator")
			.icon(loadPluginIcon())
			.priority(6)
			.panel(panel)
			.build();

		clientToolbar.addNavigation(navigationButton);
		requestAccountRefresh();
	}

	@Override
	protected void shutDown()
	{
		cancelPolling();
		linkState = GhostedLinkState.forAccount(null, null, null);
		currentAccountHash = null;

		if (navigationButton != null)
		{
			clientToolbar.removeNavigation(navigationButton);
			navigationButton = null;
		}

		panel = null;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		refreshAccountContext();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() == GameState.LOGGED_IN || currentAccountHash != null)
		{
			refreshAccountContext();
		}
	}

	private void startLinkFromPanel()
	{
		GhostedLinkState state = linkState;
		if (state.getAccountHash() == null || state.getAccountHash().isEmpty())
		{
			updateState(GhostedLinkState.forAccount(null, null, null).error("Log into Old School RuneScape before you try to link Ghosted."));
			return;
		}

		updateState(state.beginPairing());
		scheduler.execute(this::startLinkRequest);
	}

	private void startLinkRequest()
	{
		GhostedLinkState state = linkState;
		if (state.getStage() != GhostedLinkState.Stage.PAIRING)
		{
			return;
		}

		StartPairingRequest request = new StartPairingRequest(
			state.getAccountHash(),
			safeUsername(state.getUsername()),
			state.getLauncherDisplayName(),
			PLUGIN_VERSION
		);

		try
		{
			StartPairingResponse response = apiClient.startPairing(request, buildUserAgent());
			if (!Objects.equals(currentAccountHash, request.getAccountHash()))
			{
				return;
			}

			GhostedLinkState nextState = state.fromStartResponse(response);
			updateState(nextState);
			if (response.isAlreadyLinked())
			{
				cancelPolling();
				maybeShowLinkedMessage(response.getLink());
				return;
			}

			schedulePolling(nextState.getPollAfterSeconds());
			if (config.openBrowserOnStart() && nextState.canOpenBrowser())
			{
				LinkBrowser.browse(nextState.getVerificationUrl());
			}
		}
		catch (IOException ex)
		{
			LOG.warn("Failed to start Ghosted pairing", ex);
			cancelPolling();
			updateState(linkState.error(ex.getMessage()));
		}
	}

	private void refreshFromPanel()
	{
		if (linkState.canRefresh())
		{
			scheduler.execute(() -> pollPairingStatus(true));
			return;
		}

		requestAccountRefresh();
	}

	private void pollPairingStatus(boolean manual)
	{
		GhostedLinkState state = linkState;
		if (!state.canRefresh())
		{
			if (manual)
			{
				requestAccountRefresh();
			}
			return;
		}

		try
		{
			PairingStatusResponse response = apiClient.getPairingStatus(state.getPollToken(), buildUserAgent());
			if (!Objects.equals(currentAccountHash, state.getAccountHash()))
			{
				return;
			}

			GhostedLinkState nextState = state.applyStatus(response);
			updateState(nextState);
			if (!nextState.canRefresh())
			{
				cancelPolling();
			}
			if (nextState.getStage() == GhostedLinkState.Stage.LINKED)
			{
				maybeShowLinkedMessage(nextState.getLinkedAccount());
			}
		}
		catch (IOException ex)
		{
			LOG.warn("Failed to poll Ghosted pairing status", ex);
			cancelPolling();
			updateState(linkState.error(ex.getMessage()));
		}
	}

	private void openVerificationPage()
	{
		GhostedLinkState state = linkState;
		if (state.canOpenBrowser())
		{
			LinkBrowser.browse(state.getVerificationUrl());
		}
	}

	private void copyPairingCode()
	{
		GhostedLinkState state = linkState;
		if (!state.canCopyCode())
		{
			return;
		}

		Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(state.getUserCode()), null);
	}

	private void refreshAccountContext()
	{
		String nextAccountHash = null;
		String nextUsername = null;
		String nextLauncherDisplayName = blankToNull(client.getLauncherDisplayName());

		if (client.getGameState() == GameState.LOGGED_IN)
		{
			long accountHash = client.getAccountHash();
			if (hasResolvedAccountHash(accountHash))
			{
				nextAccountHash = Long.toString(accountHash);
			}

			if (client.getLocalPlayer() != null)
			{
				nextUsername = blankToNull(client.getLocalPlayer().getName());
			}
		}

		if (!Objects.equals(currentAccountHash, nextAccountHash))
		{
			currentAccountHash = nextAccountHash;
			cancelPolling();
			updateState(GhostedLinkState.forAccount(nextAccountHash, nextUsername, nextLauncherDisplayName));
			return;
		}

		updateState(linkState.withAccount(nextAccountHash, nextUsername, nextLauncherDisplayName));
	}

	private void requestAccountRefresh()
	{
		clientThread.invokeLater(this::refreshAccountContext);
	}

	private synchronized void schedulePolling(int pollAfterSeconds)
	{
		cancelPolling();
		if (pollAfterSeconds <= 0)
		{
			return;
		}

		pollFuture = scheduler.scheduleWithFixedDelay(
			() -> pollPairingStatus(false),
			pollAfterSeconds,
			pollAfterSeconds,
			TimeUnit.SECONDS
		);
	}

	private synchronized void cancelPolling()
	{
		if (pollFuture != null)
		{
			pollFuture.cancel(false);
			pollFuture = null;
		}
	}

	private void updateState(GhostedLinkState nextState)
	{
		linkState = nextState;
		if (panel != null)
		{
			panel.renderState(nextState);
		}
	}

	private void maybeShowLinkedMessage(RuneliteLinkStatus link)
	{
		if (!config.showChatConfirmation() || link == null || !link.isLinked())
		{
			return;
		}

		String username = link.getUsername() == null || link.getUsername().isEmpty()
			? "your OSRS account"
			: link.getUsername();
		clientThread.invoke(() ->
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Ghosted Authenticator linked " + username + ".", null)
		);
	}

	private BufferedImage loadPluginIcon()
	{
		try
		{
			BufferedImage image = ImageUtil.loadImageResource(GhostedAuthenticatorPlugin.class, "icon.png");
			if (image != null)
			{
				return image;
			}
		}
		catch (RuntimeException ignored)
		{
		}

		return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
	}

	private String buildUserAgent()
	{
		return "GhostedAuthenticator/" + PLUGIN_VERSION + " RuneLite";
	}

	static boolean hasResolvedAccountHash(long accountHash)
	{
		return accountHash != -1L;
	}

	private String blankToNull(String value)
	{
		if (value == null)
		{
			return null;
		}

		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private String safeUsername(String value)
	{
		String trimmed = blankToNull(value);
		return trimmed == null ? "Unknown" : trimmed;
	}
}
