package pt.ulisboa.tecnico.tuplespaces.server.domain;

import pt.ulisboa.tecnico.tuplespaces.server.domain.CriticalSectionObject;

import java.util.*;

public class ServerState {
    // Structure to store the tuples (actual data) and respective locks
    private final Map<String, Integer> tupleSpace;
    private final Map<String, Object> tupleSpaceLocks;

    // Lock to be able to wait for multiple keys (useful when reading using a pattern)
    // The only purpose of this lock is to notify (cannot be used to access a critical section)
    private final Object multipleKeysLock;

    // Structure to store all the active (awaiting) take requests and respective dependencies
    // If 2 takes have a part of the space in common, the first one has priority.
    private final List<ActiveTakeObject> activeTakes;

    // Structure to store the queues to access the critical section and respective locks
    private final List<CriticalSectionObject> queue;
    private final Object queueLock;

    public ServerState() {
        this.tupleSpace = new HashMap<>();
        this.tupleSpaceLocks = new HashMap<>();
        this.multipleKeysLock = new Object();

        this.activeTakes = new ArrayList<ActiveTakeObject>();

        this.queue = new ArrayList<CriticalSectionObject>();
        this.queueLock = new Object();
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

        synchronized (this.multipleKeysLock) {
            this.multipleKeysLock.notifyAll();
        }
    }

    private String getMatchingTuple(String query, boolean acceptRegex, ActiveTakeObject currentTake) throws InterruptedException {
        // If query is a specific tuple make sure it is created (to be able to wait for it)
        if (!acceptRegex && !this.tupleSpace.containsKey(query)) {
            createNewEntry(query, 0);
        }

        while (true) {
            for (String key : this.tupleSpace.keySet()) {
                if (currentTake == null) {  // Read operation
                    if ((acceptRegex && key.matches(query)) || (!acceptRegex && key.equals(query))) {
                        synchronized (this.tupleSpaceLocks.get(key)) {
                            if (this.tupleSpace.get(key) > 0) return key;   // Exists at least 1 tuple
                        }
                    }
                } else {    // Take operation
                    if (currentTake.includes(key)) {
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

    public String read(String pattern) throws InterruptedException {
        return getMatchingTuple(pattern, isRegex(pattern), null);
    }

    public String take(String query, List<String> excludedSpaces) throws InterruptedException {
        System.out.println("[TAKE OPERATION] EXCLUDED SPACES: " + excludedSpaces.toString());

        // Insert new active take
        ActiveTakeObject currentTake = new ActiveTakeObject(query, excludedSpaces);
        this.activeTakes.add(currentTake);

        // If query is a specific tuple make sure it is created (to be able to wait for it)
        // if (!this.tupleSpace.containsKey(query)) {
        //     createNewEntry(query, 0);
        // }

        String matching_tuple = getMatchingTuple(query, isRegex(query), currentTake);
        synchronized (this.tupleSpaceLocks.get(matching_tuple)) {
            this.tupleSpace.put(matching_tuple, this.tupleSpace.get(matching_tuple) - 1);
        }

        // Remove current request space from all the excluded spaces of other requests (below)
        boolean is_below = false;
        for (ActiveTakeObject activeTake : activeTakes) {
            // Remove current request space from below request exclusion list (if exists)
            if (is_below) activeTake.remove_exclusion(currentTake.get_request());

            if (activeTake == currentTake) is_below = true;
        }

        // Remove current request from activeTakes list
        this.activeTakes.remove(currentTake);

        return matching_tuple;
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


    // This function iterates through the queue and finds all the previous take requests that cover space in common.
    // Also, it creates a list of all the requests mentioned above.
    private List<String> createExcludedList(int clientId, String searchPattern) {
        List<String> excludedSpaces = new ArrayList<String>();

        for (CriticalSectionObject object : this.queue) {
            // Check if there is covered space in common
            if (searchPattern.matches(object.getSearchPattern()) ||
                object.getSearchPattern().matches(searchPattern)) {
                excludedSpaces.add(object.getSearchPattern());
            }
        }

        return excludedSpaces;
    }
    
    public List<String> enterCriticalSection(int clientId, String searchPattern) throws InterruptedException {
        synchronized (this.queueLock) {
            // Find spaces to be excluded for this take operation.
            List<String> excludedSpaces = createExcludedList(clientId, searchPattern);

            // Add this to the end of the queue
            this.queue.add(new CriticalSectionObject(clientId, searchPattern));

            return excludedSpaces;
            // Wait for the client's time
            // while (!this.queue.isEmpty() && hasPreviousMatch(clientId, searchPattern)) {
            //     this.queueLock.wait();
            // }
        }
    }

    public void exitCriticalSection(int clientId, String searchPattern) {
        synchronized (this.queueLock) {
            int this_index = 0;
            while (this_index < this.queue.size()) {
                if (this.queue.get(this_index).getClientId() == clientId) break;

                this_index++;
            }

            // if (this_index == this.queue.size()) {
            //     System.out.println("Error! Client has left the queue unexpectedly");
            // }

            this.queue.remove(this_index);
            this.queueLock.notifyAll();
        }
    }
}
