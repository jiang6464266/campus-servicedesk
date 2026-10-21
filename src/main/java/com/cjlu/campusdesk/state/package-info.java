/**
 * Ticket state machine (State pattern).
 *
 * <p>TicketState interface with one concrete class per state:
 * NewState, AssignedState, InProgressState, ResolvedState, ClosedState,
 * ReopenedState. Illegal transitions are rejected here, not with if-else
 * chains in the service layer.
 */
package com.cjlu.campusdesk.state;
