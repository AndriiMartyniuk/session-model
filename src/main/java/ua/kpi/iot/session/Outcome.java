package ua.kpi.iot.session;

import java.util.Map;
import java.util.Set;

/**
 * Prediction for one affected session.
 *
 * @param afterDisturbance validity before the device returns
 * @param afterReturn validity once the exchange started by the return has finished, before any later Register
 * @param work recovery work K, in operations
 * @param unrecoverable components lost for good, Lambda; always read together with {@code work}
 */
public record Outcome(Map<Component, Validity> afterDisturbance, Map<Component, Validity> afterReturn, Work work,
		Set<Component> unrecoverable) {

	/** The device counts as registered, but its observations do not work and nothing in progress will restore them. */
	public boolean silentlyBroken() {
		return afterReturn.get(Component.REGISTRATION) == Validity.VALID
				&& afterReturn.get(Component.OBSERVATIONS) != Validity.VALID;
	}

}
