package ua.kpi.iot.session;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import ua.kpi.iot.session.Configuration.RestorePolicy;

import static ua.kpi.iot.session.Component.*;
import static ua.kpi.iot.session.Validity.*;

/** Calculator: (disturbance, configuration, return path, number of observations) to {@link Outcome}. */
public final class SessionModel {

	private SessionModel() {
	}

	public static Outcome predict(Disturbance disturbance, Configuration configuration, ReturnPath path,
			int observations) {
		return predict(disturbance, configuration, path, observations, false);
	}

	/** @param withinLag the session changed within the replication lag before a crash (asynchronous placement) */
	public static Outcome predict(Disturbance disturbance, Configuration configuration, ReturnPath path,
			int observations, boolean withinLag) {
		if (observations < 0) {
			throw new IllegalArgumentException("observations < 0");
		}
		Map<Component, Validity> lost = disturbance.loss(configuration, withinLag);
		boolean sendsUpdate = path == ReturnPath.UPDATE && disturbance.deviceKeepsRegistration();
		// the server accepts an Update for any registration it holds: it cannot tell a stale one from a valid one
		boolean updateAccepted = sendsUpdate && lost.get(REGISTRATION) != ABSENT;
		boolean observesAgain = !updateAccepted || configuration.restore() == RestorePolicy.ON_NEW_CONNECTION;

		Map<Component, Validity> returned = new EnumMap<>(lost);
		returned.put(TLS, VALID);
		returned.put(REGISTRATION, VALID);
		returned.put(ROUTE, VALID);
		if (observations == 0 || observesAgain) {
			returned.put(OBSERVATIONS, VALID);
		}

		Set<Component> unrecoverable = EnumSet.noneOf(Component.class);
		for (Component component : EnumSet.of(QUEUE, IN_FLIGHT)) {
			if (lost.get(component) == ABSENT) {
				unrecoverable.add(component);
			}
		}

		boolean resumed = disturbance.tlsResumable(configuration);
		Work work = new Work(resumed ? 0 : 1, resumed ? 1 : 0, updateAccepted ? 0 : 1, sendsUpdate ? 1 : 0,
				observesAgain ? observations : 0);
		return new Outcome(lost, Collections.unmodifiableMap(returned), work,
				Collections.unmodifiableSet(unrecoverable));
	}

}
