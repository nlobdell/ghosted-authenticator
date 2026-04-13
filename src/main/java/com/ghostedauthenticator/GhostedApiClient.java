package com.ghostedauthenticator;

import com.google.gson.Gson;
import com.ghostedauthenticator.model.PairingStatusResponse;
import com.ghostedauthenticator.model.StartPairingRequest;
import com.ghostedauthenticator.model.StartPairingResponse;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import javax.inject.Inject;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

final class GhostedApiClient
{
	private static final MediaType JSON = MediaType.parse("application/json");

	private final OkHttpClient okHttpClient;
	private final Gson gson;
	private final GhostedAuthenticatorConfig config;

	@Inject
	GhostedApiClient(OkHttpClient okHttpClient, Gson gson, GhostedAuthenticatorConfig config)
	{
		this.okHttpClient = okHttpClient;
		this.gson = gson;
		this.config = config;
	}

	StartPairingResponse startPairing(StartPairingRequest request, String userAgent) throws IOException
	{
		Request httpRequest = new Request.Builder()
			.url(apiBaseUrl() + "/api/runelite/pairings/start")
			.header("Accept", "application/json")
			.header("Content-Type", "application/json")
			.header("User-Agent", userAgent)
			.post(RequestBody.create(JSON, gson.toJson(request)))
			.build();

		return executeJson(httpRequest, StartPairingResponse.class);
	}

	PairingStatusResponse getPairingStatus(String pollToken, String userAgent) throws IOException
	{
		String encodedToken = URLEncoder.encode(pollToken, StandardCharsets.UTF_8.name()).replace("+", "%20");
		Request httpRequest = new Request.Builder()
			.url(apiBaseUrl() + "/api/runelite/pairings/status?pollToken=" + encodedToken)
			.header("Accept", "application/json")
			.header("User-Agent", userAgent)
			.get()
			.build();

		return executeJson(httpRequest, PairingStatusResponse.class);
	}

	private String apiBaseUrl()
	{
		String configured = config.apiBaseUrl();
		if (configured == null || configured.trim().isEmpty())
		{
			return "https://ghosted.smirkhub.com";
		}
		return configured.trim().replaceAll("/+$", "");
	}

	private <T> T executeJson(Request request, Class<T> type) throws IOException
	{
		try (Response response = okHttpClient.newCall(request).execute())
		{
			if (response.body() == null)
			{
				throw new IOException("Ghosted returned an empty response body.");
			}

			String body = response.body().string();
			if (!response.isSuccessful())
			{
				throw new IOException(extractError(body, response.code()));
			}

			T payload = gson.fromJson(body, type);
			if (payload == null)
			{
				throw new IOException("Ghosted returned an unreadable response.");
			}

			return payload;
		}
	}

	private String extractError(String body, int statusCode)
	{
		try
		{
			ApiErrorResponse error = gson.fromJson(body, ApiErrorResponse.class);
			if (error != null && error.error != null && !error.error.trim().isEmpty())
			{
				return error.error.trim();
			}
		}
		catch (RuntimeException ignored)
		{
		}

		return "Ghosted request failed with HTTP " + statusCode + ".";
	}

	private static final class ApiErrorResponse
	{
		private String error;
	}
}
