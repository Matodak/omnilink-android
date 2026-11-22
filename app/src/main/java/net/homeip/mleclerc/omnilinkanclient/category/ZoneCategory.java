package net.homeip.mleclerc.omnilinkanclient.category;

import java.text.MessageFormat;

import net.homeip.mleclerc.omnilinkanclient.R;
import net.homeip.mleclerc.omnilinkanclient.model.ModelException;
import net.homeip.mleclerc.omnilinkanclient.model.ZoneModel;
import net.homeip.mleclerc.omnilinkanclient.model.ZoneModelListener;
import net.homeip.mleclerc.omnilinkanclient.model.SystemModel;
import net.homeip.mleclerc.omnilinkanclient.model.SystemModelListener;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.PhoneLineStatus;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.SecurityMode;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.SystemStatus;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.LatchedAlarmStatus;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.ZoneCondition;
import net.homeip.mleclerc.omnilinkanclient.util.EnumLabel;
import android.content.Context;
import android.os.Handler;
import java.util.concurrent.ExecutorService;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ZoneCategory extends Category implements ZoneModelListener, SystemModelListener {
	private static EnumLabel[] ZONES_CONDITIONS;
	private static EnumLabel[] ZONE_LATCHED_ALARM_STATUSES;
	private static final SecurityMode[] ARM_SECURITY_MODES = new SecurityMode[] {
			SecurityMode.DAY, SecurityMode.NIGHT, SecurityMode.AWAY
	};

	private ZoneModel zoneModel;
	private SystemModel systemModel;
	View[] zoneViews;
	private ImageView[] zoneStatusIcons;
	private Button[] zoneActionButtons;
	private boolean[] zoneBypassedStates;
	private boolean[] zoneArmedStates;
	private Button mainAreaActionButton;
	private ImageView mainAreaStatusIcon;
	
	public ZoneCategory(Context context, ZoneModel zoneModel, SystemModel systemModel,
			DisplayMetrics displayMetrics, ExecutorService executor) {
		super(context, displayMetrics, executor);
		
		this.zoneModel = zoneModel;
		this.systemModel = systemModel;

		ZONES_CONDITIONS = new EnumLabel[] { 
			new EnumLabel<ZoneCondition>(ZoneCondition.NOT_READY, getContext().getString(R.string.ZONE_CONDITION_NOT_READY)),
			new EnumLabel<ZoneCondition>(ZoneCondition.SECURE, getContext().getString(R.string.ZONE_CONDITION_SECURE)),
			new EnumLabel<ZoneCondition>(ZoneCondition.TROUBLE, getContext().getString(R.string.ZONE_CONDTION_TROUBLE))
		};

		ZONE_LATCHED_ALARM_STATUSES = new EnumLabel[] {
			new EnumLabel<LatchedAlarmStatus>(LatchedAlarmStatus.RESET, getContext().getString(R.string.ZONE_LATCHED_ALARM_STATUS_RESET)),
			new EnumLabel<LatchedAlarmStatus>(LatchedAlarmStatus.SECURE, getContext().getString(R.string.ZONE_LATCHED_ALARM_STATUS_SECURE)),
			new EnumLabel<LatchedAlarmStatus>(LatchedAlarmStatus.TRIPPED, getContext().getString(R.string.ZONE_LATCHED_ALARM_STATUS_TRIPPED))
		};
	}


	@Override
	public String getName() {
		return getContext().getString(R.string.SECURITY);
	}
	
	@Override
	public View[] getViews() {
		int zoneCount = zoneModel.getZoneCount();
		zoneViews = new View[zoneCount];
		zoneStatusIcons = new ImageView[zoneCount];
		zoneActionButtons = new Button[zoneCount];
		zoneBypassedStates = new boolean[zoneCount];
		zoneArmedStates = new boolean[zoneCount];
		java.util.ArrayList<View> views = new java.util.ArrayList<View>();

		Execution armExec = new Execution() {
			public boolean execute(Object selection) throws ModelException {
				SecurityMode securityMode = (SecurityMode) selection;
				return systemModel.setSecurityMode(securityMode);
			}
		};
		Execution disarmExec = new Execution() {
			public boolean execute(Object selection) throws ModelException {
				return systemModel.setSecurityMode(net.homeip.mleclerc.omnilinkanclient.model.enumeration.SecurityMode.DISARM);
			}
		};
		views.add(createMainAreaRowView(armExec, disarmExec));

		for (int i = 0; i < zoneCount; i++) {
			final int zoneIndex = i;
			final int zoneNumber = zoneModel.getZoneNumber(i);
			String zoneName = zoneModel.getZoneName(i);
			ZoneCondition zoneCondition = zoneModel.getZoneCondition(i);
			LatchedAlarmStatus latchedAlarmStatus = zoneModel.getLatchedAlarmStatus(i);
			boolean zoneBypassed = zoneModel.isZoneBypassed(i);
			boolean zoneArmed = zoneModel.isZoneArmed(i);
			zoneBypassedStates[i] = zoneBypassed;
			zoneArmedStates[i] = zoneArmed;
			Execution zoneExec = new Execution() {				
				public boolean execute(Object selection) throws ModelException {
					Boolean bypassRequested = (Boolean) selection;
					return bypassRequested.booleanValue() ? zoneModel.bypassZone(zoneNumber) : zoneModel.restoreZone(zoneNumber);
				}
			};
			final View zoneView = createZoneRowView(zoneIndex,
					MessageFormat.format(getContext().getString(R.string.ZONE_NAME), new Object[] {Integer.valueOf(zoneNumber), zoneName}),
					zoneBypassed, zoneArmed, zoneCondition, latchedAlarmStatus, zoneExec);
			zoneViews[i] = zoneView;
			views.add(zoneView);
		}
		
		return views.toArray(new View[0]);
	}
	
	@Override
	public boolean isLoaded() {
		return zoneModel.isLoaded() && systemModel.isLoaded();
	}

	@Override
	public void reset() {
		zoneModel.reset();
	}
	
	@Override
	public void load() throws ModelException {
		this.zoneModel.addListener(this);
		this.systemModel.addListener(this);
		this.systemModel.load();
		zoneModel.load();
	}

	@Override
	public void destroy() {
		super.destroy();
		
		zoneModel.removeListener(this);
		systemModel.removeListener(this);
		
		zoneModel.destroy();
	}

	@Override
	public void zoneStatusChanged(final int index, final boolean zoneBypassed, final boolean zoneArmed, final ZoneCondition zoneCondition, final LatchedAlarmStatus latchedAlarmStatus) {
		Handler refresh = new Handler(Looper.getMainLooper());
		refresh.post(new Runnable() {
		    public void run()
		    {
		    	refreshZoneRow(index, zoneBypassed, zoneArmed, zoneCondition, latchedAlarmStatus);
		    }
		});
	}

	@Override
	public void securityModeChanged(SecurityMode securityMode) {
		Handler refresh = new Handler(Looper.getMainLooper());
		refresh.post(new Runnable() {
		    public void run()
		    {
		    	refreshMainAreaControls();
				refreshAllZoneRows();
		    }
		});
	}

	@Override
	public void phoneLineStatusChanged(PhoneLineStatus phoneLineStatus) {
	}

	@Override
	public void systemStatusChanged(SystemStatus systemStatus) {
	}
	
	private EnumLabel getZoneStatusLabel(ZoneCondition zoneCondition, LatchedAlarmStatus latchedAlarmStatus) {
		EnumLabel zoneConditionLabel = EnumLabel.getEnumLabel(ZONES_CONDITIONS, zoneCondition);
		EnumLabel latchedAlarmStatusLabel = EnumLabel.getEnumLabel(ZONE_LATCHED_ALARM_STATUSES, latchedAlarmStatus);
		final EnumLabel zoneStatusLabel = !latchedAlarmStatus.equals(LatchedAlarmStatus.SECURE)? latchedAlarmStatusLabel : zoneConditionLabel;
		return zoneStatusLabel;
	}

	private View createMainAreaRowView(final Execution armExec, final Execution disarmExec) {
		RelativeLayout layout = new RelativeLayout(getContext());
		LinearLayout.LayoutParams rowLayoutParams = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
		rowLayoutParams.setMargins(0, dp(1), 0, 0);
		layout.setLayoutParams(rowLayoutParams);
		layout.setBackgroundResource(R.drawable.weblink_row_background);
		layout.setPadding(dp(6), dp(4), dp(6), dp(4));

		ImageView statusIcon = new ImageView(getContext());
		statusIcon.setId(View.generateViewId());
		statusIcon.setImageResource(R.drawable.ic_zone_off_secure);
		RelativeLayout.LayoutParams iconParams = new RelativeLayout.LayoutParams(dp(18), dp(18));
		iconParams.addRule(RelativeLayout.ALIGN_PARENT_START);
		iconParams.addRule(RelativeLayout.CENTER_VERTICAL);
		iconParams.setMargins(0, 0, dp(6), 0);
		statusIcon.setLayoutParams(iconParams);
		layout.addView(statusIcon);
		mainAreaStatusIcon = statusIcon;

		LinearLayout controls = new LinearLayout(getContext());
		controls.setOrientation(LinearLayout.HORIZONTAL);
		controls.setGravity(android.view.Gravity.CENTER_VERTICAL);
		RelativeLayout.LayoutParams controlsParams = new RelativeLayout.LayoutParams(
				RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
		controls.setId(View.generateViewId());
		controlsParams.addRule(RelativeLayout.ALIGN_PARENT_END);
		controlsParams.addRule(RelativeLayout.CENTER_VERTICAL);
		controls.setLayoutParams(controlsParams);
		layout.addView(controls);

		TextView labelView = new TextView(getContext());
		labelView.setId(View.generateViewId());
		labelView.setText("Main Area");
		labelView.setTextColor(ContextCompat.getColor(getContext(), R.color.md_web_header_text));
		labelView.setTextSize(12f);
		labelView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
		labelView.setSingleLine(true);
		labelView.setEllipsize(android.text.TextUtils.TruncateAt.END);
		RelativeLayout.LayoutParams labelParams = new RelativeLayout.LayoutParams(
				RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
		labelParams.addRule(RelativeLayout.END_OF, statusIcon.getId());
		labelParams.addRule(RelativeLayout.START_OF, controls.getId());
		labelParams.addRule(RelativeLayout.CENTER_VERTICAL);
		labelParams.setMargins(0, 0, dp(8), 0);
		labelView.setLayoutParams(labelParams);
		layout.addView(labelView);

		mainAreaActionButton = new Button(getContext());
		mainAreaActionButton.setIncludeFontPadding(false);
		mainAreaActionButton.setTextSize(11f);
		mainAreaActionButton.setBackgroundResource(R.drawable.weblink_action_button);
		mainAreaActionButton.setTextColor(ContextCompat.getColor(getContext(), R.color.md_web_action_button_text));
		mainAreaActionButton.setAllCaps(false);
		mainAreaActionButton.setMinHeight(0);
		mainAreaActionButton.setMinimumHeight(0);
		mainAreaActionButton.setPadding(dp(8), dp(4), dp(8), dp(4));
		LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
		actionParams.setMargins(0, 0, 0, 0);
		mainAreaActionButton.setLayoutParams(actionParams);
		mainAreaActionButton.setOnClickListener(view -> {
			if (isDisarmedMode(systemModel.getSecurityMode())) {
				displayArmModeSelectionDialog(armExec);
			} else {
				executeAction(disarmExec, null);
			}
		});
		controls.addView(mainAreaActionButton);

		refreshMainAreaControls();
		return layout;
	}

	private View createZoneRowView(final int zoneIndex, String zoneLabel, boolean zoneBypassed,
			boolean zoneArmed, ZoneCondition zoneCondition, LatchedAlarmStatus latchedAlarmStatus, final Execution zoneExec) {
		RelativeLayout layout = new RelativeLayout(getContext());
		LinearLayout.LayoutParams rowLayoutParams = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
		rowLayoutParams.setMargins(0, dp(1), 0, 0);
		layout.setLayoutParams(rowLayoutParams);
		layout.setBackgroundResource(R.drawable.weblink_row_background);
		layout.setPadding(dp(6), dp(4), dp(6), dp(4));

		ImageView statusIcon = new ImageView(getContext());
		statusIcon.setId(View.generateViewId());
		statusIcon.setImageResource(R.drawable.ic_zone_off_not_secure);
		RelativeLayout.LayoutParams iconParams = new RelativeLayout.LayoutParams(dp(18), dp(18));
		iconParams.addRule(RelativeLayout.ALIGN_PARENT_START);
		iconParams.addRule(RelativeLayout.CENTER_VERTICAL);
		iconParams.setMargins(0, 0, dp(6), 0);
		statusIcon.setLayoutParams(iconParams);
		layout.addView(statusIcon);
		zoneStatusIcons[zoneIndex] = statusIcon;

		Button actionButton = new Button(getContext());
		actionButton.setId(View.generateViewId());
		actionButton.setIncludeFontPadding(false);
		actionButton.setTextSize(11f);
		actionButton.setBackgroundResource(R.drawable.weblink_action_button);
		actionButton.setTextColor(ContextCompat.getColor(getContext(), R.color.md_web_action_button_text));
		actionButton.setAllCaps(false);
		actionButton.setMinHeight(0);
		actionButton.setMinimumHeight(0);
		actionButton.setPadding(dp(8), dp(4), dp(8), dp(4));
		RelativeLayout.LayoutParams buttonParams = new RelativeLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
		buttonParams.addRule(RelativeLayout.ALIGN_PARENT_END);
		buttonParams.addRule(RelativeLayout.CENTER_VERTICAL);
		actionButton.setLayoutParams(buttonParams);
		actionButton.setOnClickListener(view -> {
			Boolean bypassRequested = Boolean.valueOf(!zoneBypassedStates[zoneIndex]);
			executeAction(zoneExec, bypassRequested);
		});
		layout.addView(actionButton);
		zoneActionButtons[zoneIndex] = actionButton;

		TextView labelView = new TextView(getContext());
		labelView.setText(zoneLabel);
		labelView.setTextColor(ContextCompat.getColor(getContext(), R.color.md_web_header_text));
		labelView.setTextSize(12f);
		labelView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
		labelView.setSingleLine(true);
		labelView.setEllipsize(android.text.TextUtils.TruncateAt.END);
		RelativeLayout.LayoutParams labelParams = new RelativeLayout.LayoutParams(
				RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
		labelParams.addRule(RelativeLayout.END_OF, statusIcon.getId());
		labelParams.addRule(RelativeLayout.START_OF, actionButton.getId());
		labelParams.addRule(RelativeLayout.CENTER_VERTICAL);
		labelParams.setMargins(0, 0, dp(8), 0);
		labelView.setLayoutParams(labelParams);
		layout.addView(labelView);

		refreshZoneRow(zoneIndex, zoneBypassed, zoneArmed, zoneCondition, latchedAlarmStatus);
		return layout;
	}

	private void refreshAllZoneRows() {
		if (zoneViews == null) {
			return;
		}
		for (int i = 0; i < zoneViews.length; i++) {
			ZoneCondition zoneCondition = zoneModel.getZoneCondition(i);
			LatchedAlarmStatus latchedAlarmStatus = zoneModel.getLatchedAlarmStatus(i);
			boolean zoneBypassed = zoneModel.isZoneBypassed(i);
			boolean zoneArmed = zoneModel.isZoneArmed(i);
			refreshZoneRow(i, zoneBypassed, zoneArmed, zoneCondition, latchedAlarmStatus);
		}
	}

	private void refreshZoneRow(int index, boolean zoneBypassed, boolean zoneArmed, ZoneCondition zoneCondition, LatchedAlarmStatus latchedAlarmStatus) {
		zoneBypassedStates[index] = zoneBypassed;
		zoneArmedStates[index] = zoneArmed;
		Button actionButton = zoneActionButtons[index];
		actionButton.setText(zoneBypassed ? R.string.SECURITY_ZONE_ACTION_RESTORE : R.string.SECURITY_ZONE_ACTION_BYPASS);
		setZoneIcon(zoneStatusIcons[index], zoneBypassed, zoneArmed, zoneCondition, latchedAlarmStatus);
	}

	private void setZoneIcon(ImageView icon, boolean zoneBypassed, boolean zoneArmed, ZoneCondition zoneCondition, LatchedAlarmStatus latchedAlarmStatus) {
		int drawableRes;
		if (zoneBypassed) {
			drawableRes = R.drawable.ic_zone_off_not_secure;
		} else if (zoneArmed && isSecure(zoneCondition, latchedAlarmStatus)) {
			drawableRes = R.drawable.ic_zone_on_secure;
		} else if (isSecure(zoneCondition, latchedAlarmStatus)) {
			drawableRes = R.drawable.ic_zone_off_secure;
		} else {
			drawableRes = R.drawable.ic_zone_on_not_secure;
		}
		icon.setImageResource(drawableRes);
		icon.clearColorFilter();
	}

	private boolean isSecure(ZoneCondition zoneCondition, LatchedAlarmStatus latchedAlarmStatus) {
		return latchedAlarmStatus == LatchedAlarmStatus.SECURE && zoneCondition == ZoneCondition.SECURE;
	}

	private boolean isDisarmedMode(SecurityMode securityMode) {
		return securityMode == null || securityMode == SecurityMode.DISARM || securityMode == SecurityMode.OFF;
	}

	private void refreshMainAreaControls() {
		if (mainAreaActionButton == null || mainAreaStatusIcon == null) {
			return;
		}
		boolean disarmed = isDisarmedMode(systemModel.getSecurityMode());
		mainAreaStatusIcon.setImageResource(disarmed ? R.drawable.ic_zone_off_secure : R.drawable.ic_zone_on_secure);
		mainAreaActionButton.setText(disarmed ? R.string.SECURITY_ACTION_ARM : R.string.SECURITY_ACTION_DISARM);
	}

	private void displayArmModeSelectionDialog(final Execution armExec) {
		final String[] options = new String[] {
				getContext().getString(R.string.SECURITY_MODE_DAY),
				getContext().getString(R.string.SECURITY_MODE_NIGHT),
				getContext().getString(R.string.SECURITY_MODE_AWAY)
		};
		new MaterialAlertDialogBuilder(getContext())
				.setTitle(R.string.SECURITY_ACTION_ARM)
				.setItems(options, (dialog, which) -> executeAction(armExec, ARM_SECURITY_MODES[which]))
				.show();
	}
}