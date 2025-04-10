package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.*;

public class ServerState {
    // Structure to store the tuples (actual data) and respective locks
    private final Map<String, Integer> tupleSpace;
    private final Map<String, Object> tupleSpaceLocks;

    // Lock to be able to wait for multiple keys (useful when reading using a pattern)
    // The only purpose of this lock is to notify (cannot be used to access a critical section)
    private final Object multipleKeysLock;

    // Lock to add a new tuple or to iterate through the tupleSpace
    private final Object tupleSpaceGlobalLock;


    // Structure to store the queues to access the critical section and respective locks
    private final List<CriticalSectionObject> queue;
    private final Object queueLock;

    public ServerState() {
        this.tupleSpace = new HashMap<>();
        this.tupleSpaceLocks = new HashMap<>();
        this.multipleKeysLock = new Object();
        this.queue = new ArrayList<CriticalSectionObject>();
        this.queueLock = new Object();
        this.tupleSpaceGlobalLock = new Object();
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

    private String getMatchingTuple(String query, boolean acceptRegex) throws InterruptedException {
        // If query is a specific tuple make sure it is created (to be able to wait for it)
        synchronized(this.tupleSpaceGlobalLock) {
            if (!acceptRegex && !this.tupleSpace.containsKey(query)) {
                createNewEntry(query, 0);
            }
        }

        while (true) {
            synchronized(this.tupleSpaceGlobalLock){
                for (String key : this.tupleSpace.keySet()) {
                    if ((acceptRegex && key.matches(query)) || (!acceptRegex && key.equals(query))) {
                        synchronized (this.tupleSpaceLocks.get(key)) {
                            if (this.tupleSpace.get(key) > 0) return key;   // Exists at least 1 tuple
                        }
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

    public void put(String tuple) {
        synchronized(this.tupleSpaceGlobalLock) {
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

            // Create new tuple: "<${tuple}_extra>"
            String new_tuple = tuple;
            new_tuple.substring(0, new_tuple.length() - 2);
            new_tuple = new_tuple + "_extra>";
            if (this.tupleSpace.containsKey(new_tuple)) {
                this.tupleSpace.put(new_tuple, this.tupleSpace.get(new_tuple) + 1);
                this.tupleSpaceLocks.get(new_tuple).notifyAll();
            } else {
                createNewEntry(new_tuple, 1);
            }
            
            synchronized (this.queueLock) {
                this.queueLock.notifyAll();
            }
    
            synchronized (this.multipleKeysLock) {
                this.multipleKeysLock.notifyAll();
            }
        }
    }

    public String read(String pattern) throws InterruptedException {
        return getMatchingTuple(pattern, isRegex(pattern));
    }

    public String take(String query) throws InterruptedException {
        // If query is a specific tuple make sure it is created (to be able to wait for it)
        synchronized(this.tupleSpaceGlobalLock){
            if (!this.tupleSpace.containsKey(query)) {
                createNewEntry(query, 0);
            }
        }
    
        synchronized (this.tupleSpaceLocks.get(query)) {
            String matching_tuple = getMatchingTuple(query, isRegex(query));
            this.tupleSpace.put(matching_tuple, this.tupleSpace.get(matching_tuple) - 1);
            return matching_tuple;
        }
    }

    public List<String> getTupleSpacesState() {
        List<String> allTuples = new ArrayList<>();
        synchronized(this.tupleSpaceGlobalLock){
            for (String key : this.tupleSpace.keySet()) {
                synchronized (this.tupleSpaceLocks.get(key)) {
                    for (int i = 0; i < this.tupleSpace.get(key); i++) {
                        allTuples.add(key);
                    }
                }
            }
        }
        return allTuples;
    }

    public List<String> enterCriticalSection(int clientId, String searchPattern) throws InterruptedException {
        synchronized (this.queueLock) {
            // Add this to the end of the queue
            this.queue.add(new CriticalSectionObject(clientId, searchPattern));

            while (!this.queue.isEmpty()) {
                // Check if there's any match and create a list with all the matches (available to take)
                List<String> availableTuples = new ArrayList<>();
                synchronized(this.tupleSpaceGlobalLock) {
                    for (String storedTuple : tupleSpace.keySet()) {
                        if (storedTuple.matches(searchPattern) && tupleSpace.get(storedTuple) > 0) {
                            // Match found. Check if any other previous active take is matched.
                            for (CriticalSectionObject object : this.queue) {
                                if (storedTuple.matches(object.getSearchPattern()) && object.getClientId() != clientId) {
                                    // Some previous active take is matched -> current take keeps waiting for its time
                                    break;
                                } else if (object.getClientId() == clientId) {
                                    // No previous active take is matched -> current take enters the critical section
                                    availableTuples.add(storedTuple);
                                    break;
                                }
                            }
                        }
                    }
                }

                if (availableTuples.size() > 0) return availableTuples;

                // If there is no available tuples, wait until exist at least one
                this.queueLock.wait();
            }
        }

        return new ArrayList<>();
    }

    public void exitCriticalSection(int clientId) {

        synchronized (this.queueLock) {
            int this_index = 0;

            // Find current take request index in queue
            while (this_index < this.queue.size()) {
                if (this.queue.get(this_index).getClientId() == clientId) {
                    // Remove current take request from queue
                    this.queue.remove(this_index);
                    this.queueLock.notifyAll();
                    break;
                }
                this_index++;
            }
        }
    }
}