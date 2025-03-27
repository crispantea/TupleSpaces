package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.HashMap;
import java.util.Map;

public class ServerService {

    private final Map<Integer, Integer> clientsMap;
    private final Map<Integer, Object> clientsMapLocks;

    public ServerService() {
        this.clientsMap = new HashMap<>();
        this.clientsMapLocks = new HashMap<>();
    }

    public void waitForClientSequence(int clientId, int clientSequenceNumber) throws InterruptedException {
        synchronized (this.clientsMapLocks.computeIfAbsent(clientId, k -> new Object())) {
            this.clientsMap.putIfAbsent(clientId, 0); // Creates if does not exists
            
            // Waits until the client's sequence number matches the expected next command.
            while (this.clientsMap.get(clientId) + 1 != clientSequenceNumber) {
                this.clientsMapLocks.get(clientId).wait();
            }
        }
    }

    public void exitFunction(int clientId, int clientSequenceNumber) {
        synchronized (this.clientsMapLocks.computeIfAbsent(clientId, k -> new Object())) {
            // Updates the the dictionary to the last command's sequence number
            this.clientsMap.put(clientId, clientSequenceNumber);
            this.clientsMapLocks.get(clientId).notifyAll();
        }
    }

}
