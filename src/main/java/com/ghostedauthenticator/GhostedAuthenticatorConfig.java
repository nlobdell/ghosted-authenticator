package com.ghostedauthenticator;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("ghostedauthenticator")
public interface GhostedAuthenticatorConfig extends Config
{
	@ConfigItem(
		keyName = "openBrowserOnStart",
		name = "Open browser automatically",
		description = "Open the Ghosted verification page right after a pairing starts",
		position = 0,
		warning = "This plugin sends your RuneScape account hash and current username to ghosted.smirkhub.com when you choose to link your account."
	)
	default boolean openBrowserOnStart()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showChatConfirmation",
		name = "Show chat confirmation",
		description = "Post a game message when Ghosted confirms the link",
		position = 1
	)
	default boolean showChatConfirmation()
	{
		return true;
	}

	@ConfigItem(
		keyName = "apiBaseUrl",
		name = "API base URL (advanced)",
		description = "Override the Ghosted API base URL for local development",
		position = 2
	)
	default String apiBaseUrl()
	{
		return "https://ghosted.smirkhub.com";
	}
}
