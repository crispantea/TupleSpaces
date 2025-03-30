package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.HashMap;
import java.util.Map;

public class ServerService {

    private final Map<Integer, Integer> clientsMap = new HashMap<>(); // Stores the last executed sequence number for each client
    private final Map<Integer, Integer> lastExecutingClientsMap = new HashMap<>(); // Stores the last sequence number that is still executing
    private final Map<Integer, Boolean> lastOperationWasRead = new HashMap<>(); // Tracks whether the last operation was a read
    private final Map<Integer, Object> clientsMapLocks = new HashMap<>(); // Locks for synchronizing client access

    public void waitForClientSequence(int clientId, int clientSequenceNumber, boolean isRead) throws InterruptedException {
        synchronized (this.clientsMapLocks.computeIfAbsent(clientId, k -> new Object())) {
            this.clientsMap.putIfAbsent(clientId, 0);
            this.lastExecutingClientsMap.putIfAbsent(clientId, 0);
            this.lastOperationWasRead.putIfAbsent(clientId, false);

            // Wait until this operation is the next one in sequence:
            // The first condition ensures that an operation only proceeds if it is the next expected sequence number.
            // The second condition allows read operations to proceed consecutively without being blocked, but only if:
            //      The operation is a read (isRead is true).
            //      The last operation was also a read.
            //      The read operation is immediately after the last executing operation (this is "recursive" for
            //      consecutive reads).
            while (this.clientsMap.get(clientId) + 1 != clientSequenceNumber &&
                   !(isRead && lastOperationWasRead.get(clientId) && clientSequenceNumber == lastExecutingClientsMap.get(clientId) + 1)) {
                this.clientsMapLocks.get(clientId).wait();
            }

            // Once the operation is allowed to proceed, update the last executing sequence number
            lastExecutingClientsMap.put(clientId, clientSequenceNumber);

            if (isRead) {
                // If the operation is a read, mark it as the last operation
                lastOperationWasRead.put(clientId, true);
                this.clientsMapLocks.get(clientId).notifyAll(); // Notify waiting threads to allow consecutive reads
            } else {
                // If it's not a read operation, reset the read tracking flag
                lastOperationWasRead.put(clientId, false);
            }
        }
    }

    public void exitFunction(int clientId) {
        synchronized (this.clientsMapLocks.computeIfAbsent(clientId, k -> new Object())) {
            // If the first operation is a take, initialize its sequence number (edge case)
            this.clientsMap.putIfAbsent(clientId, 0);
            // Increment the client's sequence number
            this.clientsMap.put(clientId, this.clientsMap.get(clientId) + 1);
            
            // Notify all waiting threads that the sequence number has advanced
            this.clientsMapLocks.get(clientId).notifyAll();
        }
    }
}
