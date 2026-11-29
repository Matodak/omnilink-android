package net.homeip.mleclerc.omnilinkanclient.category;

import net.homeip.mleclerc.omnilinkanclient.R;
import net.homeip.mleclerc.omnilinkanclient.model.InformationModel;
import net.homeip.mleclerc.omnilinkanclient.model.ModelException;
import net.homeip.mleclerc.omnilinkanclient.model.SystemModel;
import net.homeip.mleclerc.omnilinkanclient.model.SystemModelListener;
import net.homeip.mleclerc.omnilinkanclient.model.ThermostatModel;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.PhoneLineStatus;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.SecurityMode;
import net.homeip.mleclerc.omnilinkanclient.model.enumeration.SystemStatus;
import android.content.Context;
import java.util.concurrent.ExecutorService;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

public class SystemCategory extends Category implements SystemModelListener {
	private InformationModel infoModel;
	private SystemModel systemModel;
	private ThermostatModel thermostatModel;
	private View mainAreaStatusRow;
	private View phoneLineStatusRow;
	
	public SystemCategory(Context context, InformationModel infoModel, SystemModel systemModel, ThermostatModel thermostatModel,
			DisplayMetrics displayMetrics, ExecutorService executor) {
		super(context, displayMetrics, executor);
		
		this.infoModel = infoModel;
		this.systemModel = systemModel;
		this.thermostatModel = thermostatModel;
	}

	@Override
	public String getName() {
		return getContext().getString(R.string.SYSTEM);
	}
	
	@Override
	public View[] getViews() {
		java.util.ArrayList<View> views = new java.util.ArrayList<View>();
		views.add(createPageHeaderView(getContext().getString(R.string.SYSTEM)));
		views.add(createSectionHeaderView(getContext().getString(R.string.HOME_SECTION_SYSTEM_INFORMATION)));
		views.add(createIconLabelAndTextView(R.drawable.icon_ico,
				getContext().getString(R.string.HOME_FIELD_DATE_TIME), formatHomeDateTime(systemModel.getDate())));
		mainAreaStatusRow = createIconLabelAndTextView(getSecurityModeIcon(systemModel.getSecurityMode()),
				getContext().getString(R.string.HOME_FIELD_MAIN_AREA), getSecurityModeHomeLabel(systemModel.getSecurityMode()));
		views.add(mainAreaStatusRow);
		views.add(createIconLabelAndTextView(R.drawable.icon_message,
				getContext().getString(R.string.LOCAL_PHONE_NUMBER), infoModel.getLocalPhoneNumber()));
		phoneLineStatusRow = createIconLabelAndTextView(R.drawable.icon_statusok_2,
				getContext().getString(R.string.PHONE_LINE_STATUS), getPhoneLineStatusLabel(systemModel.getPhoneLineStatus()));
		views.add(phoneLineStatusRow);
		views.add(createIconLabelAndTextView(R.drawable.icon_sunrise,
				getContext().getString(R.string.HOME_FIELD_SUNRISE), formatHomeTime(systemModel.getSunrise())));
		views.add(createIconLabelAndTextView(R.drawable.icon_sunset,
				getContext().getString(R.string.HOME_FIELD_SUNSET), formatHomeTime(systemModel.getSunset())));

		if (thermostatModel.isLoaded()) {
			views.add(createSectionHeaderView(getContext().getString(R.string.HOME_SECTION_TEMPERATURE)));
			views.add(createIconLabelAndTextView(R.drawable.icon_thermostat,
					getContext().getString(R.string.HOME_FIELD_THERMOSTAT),
					thermostatModel.getCurrentTemperature() + "\u00B0"));
		}
		return views.toArray(new View[0]);
	}

	@Override
	public boolean isLoaded() {
		return systemModel.isLoaded() && infoModel.isLoaded();
	}

	@Override
	public void reset() {
		infoModel.reset();
		systemModel.reset();
	}	
	
	@Override
	public void load() throws ModelException {
		systemModel.addListener(this);
		infoModel.load();
		systemModel.load();
		thermostatModel.load();
	}

	@Override
	public void destroy() {
		super.destroy();
		
		systemModel.removeListener(this);
		
		infoModel.destroy();
		systemModel.destroy();
	}

	@Override
	public void securityModeChanged(final SecurityMode securityMode) {
		runOnUiThread(() -> refreshMainAreaStatusRow(securityMode));
	}

	@Override
	public void phoneLineStatusChanged(final PhoneLineStatus phoneLineStatus) {
		runOnUiThread(() -> refreshPhoneLineStatusRow(phoneLineStatus));
	}

	@Override
	public void systemStatusChanged(final SystemStatus systemStatus) {
	}

	private String formatHomeTime(long timeMillis) {
		return android.text.format.DateFormat.format("h:mm a", timeMillis).toString();
	}

	private String formatHomeDateTime(long timeMillis) {
		return android.text.format.DateFormat.format("MM/dd/yyyy h:mm a", timeMillis).toString();
	}

	private int getSecurityModeIcon(SecurityMode securityMode) {
		if (securityMode == SecurityMode.DISARM || securityMode == SecurityMode.OFF) {
			return R.drawable.icon_offsecure;
		}
		return R.drawable.icon_onsecure;
	}

	private String getSecurityModeHomeLabel(SecurityMode securityMode) {
		if (securityMode == SecurityMode.DISARM || securityMode == SecurityMode.OFF) return getContext().getString(R.string.HOME_SECURITY_DISARMED);
		if (securityMode == SecurityMode.DAY) return getContext().getString(R.string.HOME_SECURITY_ARMED_DAY);
		if (securityMode == SecurityMode.DAY_INSTANT) return getContext().getString(R.string.HOME_SECURITY_ARMED_DAY_INSTANT);
		if (securityMode == SecurityMode.NIGHT) return getContext().getString(R.string.HOME_SECURITY_ARMED_NIGHT);
		if (securityMode == SecurityMode.NIGHT_DELAYED) return getContext().getString(R.string.HOME_SECURITY_ARMED_NIGHT_DELAYED);
		if (securityMode == SecurityMode.AWAY) return getContext().getString(R.string.HOME_SECURITY_ARMED_AWAY);
		if (securityMode == SecurityMode.VACATION) return getContext().getString(R.string.HOME_SECURITY_ARMED_VACATION);
		return securityMode.toString();
	}

	private String getPhoneLineStatusLabel(PhoneLineStatus phoneLineStatus) {
		if (phoneLineStatus == PhoneLineStatus.DEAD) return getContext().getString(R.string.PHONE_LINE_STATUS_DEAD);
		if (phoneLineStatus == PhoneLineStatus.OFF_HOOK) return getContext().getString(R.string.PHONE_LINE_STATUS_OFF_HOOK);
		if (phoneLineStatus == PhoneLineStatus.ON_HOOK) return getContext().getString(R.string.PHONE_LINE_STATUS_ON_HOOK);
		if (phoneLineStatus == PhoneLineStatus.RING) return getContext().getString(R.string.PHONE_LINE_STATUS_RING);
		return getContext().getString(R.string.PHONE_LINE_STATUS_UNKNOWN);
	}

	private void refreshMainAreaStatusRow(SecurityMode securityMode) {
		if (mainAreaStatusRow == null) {
			return;
		}
		updateIconRow(mainAreaStatusRow, getSecurityModeIcon(securityMode), getSecurityModeHomeLabel(securityMode));
	}

	private void refreshPhoneLineStatusRow(PhoneLineStatus phoneLineStatus) {
		if (phoneLineStatusRow == null) {
			return;
		}
		updateIconRow(phoneLineStatusRow, R.drawable.icon_statusok_2, getPhoneLineStatusLabel(phoneLineStatus));
	}

	private void updateIconRow(View row, int iconResId, String value) {
		if (!(row instanceof android.widget.RelativeLayout)) {
			return;
		}
		android.widget.RelativeLayout layout = (android.widget.RelativeLayout) row;
		ImageView iconView = (ImageView) layout.getChildAt(0);
		TextView valueView = (TextView) layout.getChildAt(2);
		if (iconView != null) {
			iconView.setImageResource(iconResId);
		}
		if (valueView != null) {
			valueView.setText(value);
		}
	}
}
