package ua.kpi.iot.session;

/** Recovery work of one session, in protocol operations. */
public record Work(int fullHandshakes, int resumedHandshakes, int registers, int updates, int observes) {

	/**
	 * K: time, CPU or bytes, depending on the unit of {@code cost}.
	 * @param cost measured cost of each operation (experiment E1); the library contains no default values
	 */
	public double cost(CostTable cost) {
		return fullHandshakes * cost.fullHandshake() + resumedHandshakes * cost.resumedHandshake()
				+ registers * cost.register() + updates * cost.update()
				+ (observes > 0 ? cost.observePhase() + observes * cost.observe() : 0);
	}

	/**
	 * @param observePhase fixed part of the observation phase
	 * @param observe part that grows with each observation; requests are sent at once, so the phase is fitted as
	 * {@code observePhase + m * observe} and is not the sum of the latencies of the single requests
	 */
	public record CostTable(double fullHandshake, double resumedHandshake, double register, double update,
			double observePhase, double observe) {
	}

}
