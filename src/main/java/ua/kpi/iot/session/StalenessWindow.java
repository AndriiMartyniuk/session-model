package ua.kpi.iot.session;

import java.util.OptionalDouble;

/**
 * Upper bound of W(c), the time the server holds a stale component after a disturbance at time 0. All times in
 * seconds.
 *
 * @param returnAt the device is back and its Register or Update is accepted
 * @param lastRefresh last Register or Update before the disturbance (zero or negative)
 * @param lifetime registration lifetime
 * @param cleanerPeriod period of the task that removes expired registrations; an expired one can live that much longer
 */
public record StalenessWindow(double returnAt, double lastRefresh, double lifetime, double cleanerPeriod) {

	public StalenessWindow {
		if (returnAt < 0 || lastRefresh > 0 || lifetime <= 0 || cleanerPeriod < 0) {
			throw new IllegalArgumentException("inconsistent times");
		}
	}

	private double expiry() {
		return lastRefresh + lifetime + cleanerPeriod;
	}

	public double registration() {
		return Math.max(0, Math.min(returnAt, expiry()));
	}

	/**
	 * @param restoredOnReturn the server observes again when the device returns (see {@link Outcome})
	 * @param nextRegister next Register after the return, if the device ever sends one
	 * @return empty if the window has no bound: every accepted Update renews the lifetime, so a device that returned
	 * in time and keeps updating never lets the registration, and with it the stale observations, expire
	 */
	public OptionalDouble observations(boolean restoredOnReturn, OptionalDouble nextRegister) {
		if (returnAt >= expiry()) {
			return OptionalDouble.of(Math.max(0, expiry()));
		}
		return restoredOnReturn ? OptionalDouble.of(returnAt) : nextRegister;
	}

}
