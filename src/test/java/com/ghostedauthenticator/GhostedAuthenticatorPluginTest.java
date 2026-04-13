package com.ghostedauthenticator;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class GhostedAuthenticatorPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(GhostedAuthenticatorPlugin.class);
		RuneLite.main(args);
	}
}
