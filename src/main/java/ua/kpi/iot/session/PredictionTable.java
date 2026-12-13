package ua.kpi.iot.session;

import java.util.List;

import ua.kpi.iot.session.Configuration.RestorePolicy;

/**
 * Prints the predictions for experiment E3 as CSV. Run before the experiment; the output is stored with the results
 * and compared with the measured state.
 */
public final class PredictionTable {

	static final String HEADER = "disturbance,placement,return_path,restore,reg_after_disturbance,obs_after_disturbance,"
			+ "reg_after_return,obs_after_return,full_handshakes,resumed_handshakes,registers,updates,observes";

	private PredictionTable() {
	}

	public static void main(String[] args) {
		System.out.println(HEADER);
		int observations = args.length > 0 ? Integer.parseInt(args[0]) : 2;
		for (Disturbance disturbance : List.of(Disturbance.CONNECTION_LOSS, Disturbance.INSTANCE_CRASH)) {
			for (Placement placement : Placement.values()) {
				for (ReturnPath path : ReturnPath.values()) {
					for (RestorePolicy restore : RestorePolicy.values()) {
						if (path == ReturnPath.REGISTER && restore != RestorePolicy.ON_REGISTER) {
							continue; // the policy matters only for Update
						}
						System.out.println(row(disturbance, placement, path, restore, observations));
					}
				}
			}
		}
	}

	static String row(Disturbance disturbance, Placement placement, ReturnPath path, RestorePolicy restore,
			int observations) {
		Outcome outcome = SessionModel.predict(disturbance, Configuration.of(placement).restoring(restore), path,
				observations);
		Work work = outcome.work();
		return String.join(",", disturbance.name(), placement.name(), path.name(), restore.name(),
				outcome.afterDisturbance().get(Component.REGISTRATION).name(),
				outcome.afterDisturbance().get(Component.OBSERVATIONS).name(),
				outcome.afterReturn().get(Component.REGISTRATION).name(),
				outcome.afterReturn().get(Component.OBSERVATIONS).name(), String.valueOf(work.fullHandshakes()),
				String.valueOf(work.resumedHandshakes()), String.valueOf(work.registers()),
				String.valueOf(work.updates()), String.valueOf(work.observes()));
	}

}
