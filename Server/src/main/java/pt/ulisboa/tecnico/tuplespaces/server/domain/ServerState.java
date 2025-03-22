package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.*;

public class ServerState {
    // Structure to store the tuples (actual data) and respective locks
    private final Map<String, Integer> tupleSpace;
    private final Map<String, Object> tupleSpaceLocks;

    // Lock to be able to wait for multiple keys (useful when reading using a pattern)
    // The only purpose of this lock is to notify (cannot be used to access a critical section)
    private final Object multipleKeysLock;

    // Structure to store the queues to access the critical section and respective locks
    private final List<CriticalSectionObject> queue;
    private final Object queueLock;

    // Stores last put
    private String lastPut;

    public ServerState() {
        this.tupleSpace = new HashMap<>();
        this.tupleSpaceLocks = new HashMap<>();
        this.multipleKeysLock = new Object();
        this.queue = new ArrayList<CriticalSectionObject>();
        this.queueLock = new Object();
        this.lastPut = new String();
    }

    private void createNewEntry(String tuple, int initial_value) {
        this.tupleSpace.put(tuple, initial_value);
        this.tupleSpaceLocks.put(tuple, new Object());
    }

    // Function to check if input is a regex expression (contains metacharacters)
    private static boolean isRegex(String input) {
        String regexSpecialChars = ".*+?^${}()|[]\\";  // Basic metacharacters
        for (char c : regexSpecialChars.toCharArray()) {
            if (input.indexOf(c) != -1) {
                return true;
            }
        }
        return false;
    }


    public void put(String tuple) {
        // Check if there's (or was) already the same tuple
        if (this.tupleSpace.containsKey(tuple)) {
            // Insert tuple in tupleSpace
            synchronized (this.tupleSpaceLocks.get(tuple)) {
                this.tupleSpace.put(tuple, this.tupleSpace.get(tuple) + 1);
                this.tupleSpaceLocks.get(tuple).notifyAll();
            }
        } else {
            // Create new entry (tuple)
            createNewEntry(tuple, 1);
        }
        
        this.lastPut = tuple;
        synchronized (this.queueLock) {
            this.queueLock.notifyAll();
        }

        synchronized (this.multipleKeysLock) {
            this.multipleKeysLock.notifyAll();
        }
    }

    private String getMatchingTuple(String query, boolean acceptRegex) throws InterruptedException {
        // If query is a specific tuple make sure it is created (to be able to wait for it)
        if (!acceptRegex && !this.tupleSpace.containsKey(query)) {
            createNewEntry(query, 0);
        }

        while (true) {
            for (String key : this.tupleSpace.keySet()) {
                if ((acceptRegex && key.matches(query)) || (!acceptRegex && key.equals(query))) {
                    synchronized (this.tupleSpaceLocks.get(key)) {
                        if (this.tupleSpace.get(key) > 0) return key;   // Exists at least 1 tuple
                    }
                }
            }

            if (acceptRegex) {  // Wait for any insertion (may match the pattern...)
                synchronized (this.multipleKeysLock) {
                    this.multipleKeysLock.wait();
                }
            } else {
                synchronized (this.tupleSpaceLocks.get(query)) {
                    this.tupleSpaceLocks.get(query).wait(); // Wait for specific insertion
                }
            }
        }
    }

    public String read(String pattern) throws InterruptedException {
        return getMatchingTuple(pattern, isRegex(pattern));
    }

    public String take(String query) throws InterruptedException {

        // If query is a specific tuple make sure it is created (to be able to wait for it)
        if (!this.tupleSpace.containsKey(query)) {
            createNewEntry(query, 0);
        }

        synchronized (this.tupleSpaceLocks.get(query)) {
            String matching_tuple = getMatchingTuple(query, isRegex(query));
            this.tupleSpace.put(matching_tuple, this.tupleSpace.get(matching_tuple) - 1);
            return matching_tuple;
        }
    }

    public List<String> getTupleSpacesState() {
        List<String> allTuples = new ArrayList<>();
        for (String key : this.tupleSpace.keySet()) {
            synchronized (this.tupleSpaceLocks.get(key)) {
                for (int i = 0; i < this.tupleSpace.get(key); i++) {
                    allTuples.add(key);
                }
            }
        }
        return allTuples;
    }



    public void enterCriticalSection(int clientId, String searchPattern) throws InterruptedException {
        synchronized (this.queueLock) {
            // Add this to the end of the queue
            this.queue.add(new CriticalSectionObject(clientId, searchPattern));

            // Check if there's already a tuple that matches the current request
            for (String tuple : tupleSpace.keySet()) {
                if (tuple.matches(searchPattern) && tupleSpace.get(tuple) > 0) return;
            }

            // Wait for the client's time (only enters when there's a match)
            while (!this.queue.isEmpty()) {
                if (lastPut.matches(searchPattern)) {   // Last put matches current take request
                    // Checks if lastPut doesn't match any other previous active take request
                    for (CriticalSectionObject object : this.queue) {
                        if (lastPut.matches(object.getSearchPattern()) && object.getClientId() != clientId) {
                            // Some previous active take matches -> current take keeps waiting for its time
                            break;
                        } else if (object.getClientId() == clientId) {
                            // No previous active take matches -> current take enters the critical section
                            this.lastPut = "";
                            return;
                        }
                    }
                }

                this.queueLock.wait();
            }
        }
    }

    public void exitCriticalSection(int clientId, String searchPattern) {
        synchronized (this.queueLock) {
            int this_index = 0;

            // Find current take request index in queue
            while (this_index < this.queue.size()) {
                if (this.queue.get(this_index).getClientId() == clientId) break;

                this_index++;
            }

            // if (this_index == this.queue.size()) {
            //     System.out.println("Error! Client has left the queue unexpectedly");
            // }

            // Remove current take request from queue
            this.queue.remove(this_index);
            //this.queueLock.notifyAll();
        }
    }
}
