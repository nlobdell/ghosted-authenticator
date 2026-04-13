package com.ghostedauthenticator;

import com.ghostedauthenticator.model.RuneliteLinkStatus;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

final class GhostedAuthenticatorPanel extends PluginPanel
{
	private final JLabel statusLabel = new JLabel("Ghosted Authenticator");
	private final JLabel accountLabel = new JLabel("Current account: unavailable");
	private final JLabel codeLabel = new JLabel("Pairing code: -");
	private final JTextArea detailArea = new JTextArea();
	private final JTextArea privacyArea = new JTextArea();
	private final JButton startButton = new JButton("Link Current Account");
	private final JButton openBrowserButton = new JButton("Open Verification Page");
	private final JButton copyCodeButton = new JButton("Copy Code");
	private final JButton refreshButton = new JButton("Refresh");

	GhostedAuthenticatorPanel(
		Runnable startAction,
		Runnable openBrowserAction,
		Runnable copyCodeAction,
		Runnable refreshAction)
	{
		setLayout(new BorderLayout(0, 8));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(new EmptyBorder(8, 8, 8, 8));

		JPanel content = new JPanel();
		content.setOpaque(false);
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

		statusLabel.setForeground(Color.WHITE);
		statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 15f));
		statusLabel.setAlignmentX(LEFT_ALIGNMENT);

		accountLabel.setForeground(Color.LIGHT_GRAY);
		accountLabel.setFont(FontManager.getRunescapeSmallFont());
		accountLabel.setAlignmentX(LEFT_ALIGNMENT);

		codeLabel.setForeground(Color.WHITE);
		codeLabel.setFont(FontManager.getRunescapeSmallFont());
		codeLabel.setOpaque(true);
		codeLabel.setBackground(new Color(48, 63, 159));
		codeLabel.setBorder(new EmptyBorder(4, 6, 4, 6));
		codeLabel.setAlignmentX(LEFT_ALIGNMENT);

		configureTextArea(detailArea);
		configureTextArea(privacyArea);
		privacyArea.setText(
			"Privacy: Ghosted Authenticator only sends your RuneScape account hash and current username to Ghosted when you choose Link Current Account."
		);

		JPanel buttonGrid = new JPanel(new GridLayout(2, 2, 4, 4));
		buttonGrid.setOpaque(false);
		buttonGrid.setAlignmentX(LEFT_ALIGNMENT);
		configureButton(startButton, startAction);
		configureButton(openBrowserButton, openBrowserAction);
		configureButton(copyCodeButton, copyCodeAction);
		configureButton(refreshButton, refreshAction);
		buttonGrid.add(startButton);
		buttonGrid.add(openBrowserButton);
		buttonGrid.add(copyCodeButton);
		buttonGrid.add(refreshButton);

		content.add(statusLabel);
		content.add(Box.createVerticalStrut(4));
		content.add(accountLabel);
		content.add(Box.createVerticalStrut(6));
		content.add(codeLabel);
		content.add(Box.createVerticalStrut(6));
		content.add(detailArea);
		content.add(Box.createVerticalStrut(6));
		content.add(buttonGrid);
		content.add(Box.createVerticalStrut(6));
		content.add(privacyArea);

		add(content, BorderLayout.NORTH);
	}

	void renderState(GhostedLinkState state)
	{
		SwingUtilities.invokeLater(() ->
		{
			statusLabel.setText(state.getStatusTitle());
			accountLabel.setText(buildAccountLine(state));
			codeLabel.setText(buildCodeLine(state));
			detailArea.setText(buildDetail(state));
			startButton.setEnabled(state.canStartLink());
			openBrowserButton.setEnabled(state.canOpenBrowser());
			copyCodeButton.setEnabled(state.canCopyCode());
			refreshButton.setEnabled(state.canRefresh());
		});
	}

	private String buildAccountLine(GhostedLinkState state)
	{
		String accountHash = state.getAccountHash();
		String username = state.getUsername();
		if (accountHash == null || accountHash.isEmpty())
		{
			return "Current account: log into Old School RuneScape first";
		}

		if (username == null || username.isEmpty())
		{
			return "Current account: detected (" + accountHash + "), waiting for character name";
		}

		String displayName = username;
		return "Current account: " + displayName + " (" + accountHash + ")";
	}

	private String buildCodeLine(GhostedLinkState state)
	{
		if (!state.canCopyCode())
		{
			RuneliteLinkStatus linked = state.getLinkedAccount();
			if (linked != null && linked.isLinked())
			{
				return "Linked account: " + safe(linked.getUsername(), "Ghosted member");
			}
			return "Pairing code: -";
		}

		return "Pairing code: " + safe(state.getUserCode(), "-");
	}

	private String buildDetail(GhostedLinkState state)
	{
		StringBuilder detail = new StringBuilder();
		if (state.getDetail() != null && !state.getDetail().isEmpty())
		{
			detail.append(state.getDetail());
		}

		if (state.canOpenBrowser())
		{
			if (detail.length() > 0)
			{
				detail.append('\n').append('\n');
			}
			detail.append("Verification URL:\n").append(state.getVerificationUrl());
		}

		RuneliteLinkStatus linked = state.getLinkedAccount();
		if (linked != null && linked.isLinked())
		{
			if (detail.length() > 0)
			{
				detail.append('\n').append('\n');
			}
			detail.append("Ghosted username claim: ").append(safe(linked.getUsername(), "Unknown"));
			if (linked.getLinkedAt() != null && !linked.getLinkedAt().isEmpty())
			{
				detail.append("\nLinked at: ").append(linked.getLinkedAt());
			}
		}

		return detail.toString();
	}

	private void configureTextArea(JTextArea textArea)
	{
		textArea.setEditable(false);
		textArea.setLineWrap(true);
		textArea.setWrapStyleWord(true);
		textArea.setHighlighter(null);
		textArea.setFocusable(false);
		textArea.setOpaque(false);
		textArea.setForeground(Color.LIGHT_GRAY);
		textArea.setFont(FontManager.getRunescapeSmallFont());
		textArea.setColumns(24);
		textArea.setBorder(BorderFactory.createEmptyBorder());
		textArea.setAlignmentX(LEFT_ALIGNMENT);
		Dimension preferred = textArea.getPreferredSize();
		textArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height + 48));
	}

	private void configureButton(JButton button, Runnable action)
	{
		button.setFocusable(false);
		button.addActionListener(event ->
		{
			if (action != null)
			{
				action.run();
			}
		});
	}

	private String safe(String value, String fallback)
	{
		return value == null || value.isEmpty() ? fallback : value;
	}
}
