package ua.kpi.iot.session;

/** Components of the session tuple s = (c_tau, c_rho, c_Omega, c_Q, c_Phi, c_r). */
public enum Component {

	/** TLS context of the connection, c_tau. */
	TLS(Owner.BOTH, Scope.CONNECTION),

	/** LwM2M registration, c_rho. */
	REGISTRATION(Owner.CLIENT, Scope.REGISTRATION),

	/** The set of observations, c_Omega. Over TCP an observation ends with its connection (RFC 8323, 7.4). */
	OBSERVATIONS(Owner.SERVER, Scope.CONNECTION),

	/** Operations deferred while the device is away, c_Q. */
	QUEUE(Owner.SERVER, Scope.DURABLE),

	/** Operations sent but not answered, c_Phi. */
	IN_FLIGHT(Owner.SERVER, Scope.CONNECTION),

	/** Routing record "device -> instance, epoch", c_r; by its purpose kept outside the instances. */
	ROUTE(Owner.SERVER, Scope.DURABLE);

	/** Side that initiates the recovery of the component. */
	public enum Owner {

		CLIENT, SERVER, BOTH

	}

	/** What the life of the component is bound to. */
	public enum Scope {

		CONNECTION, REGISTRATION, DURABLE

	}

	private final Owner owner;

	private final Scope scope;

	Component(Owner owner, Scope scope) {
		this.owner = owner;
		this.scope = scope;
	}

	public Owner owner() {
		return owner;
	}

	public Scope scope() {
		return scope;
	}

}
