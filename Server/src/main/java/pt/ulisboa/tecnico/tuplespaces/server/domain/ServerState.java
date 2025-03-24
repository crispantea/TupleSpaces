package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.*;

public class ServerState {
    // Structure to store the tuples (actual data) and respective locks
    private final Map<String, Integer> tupleSpace;
    private final Map<String, Object> tupleSpaceLocks;

    // String that contains the last tuple to avoid iterating trough the dictionary
    // every time and its respective lock
    private String lastTuple;
    private final Object lastTupleLock;

    // Multiple locks to prevent concurrency acessing shared structures
    private final Object multipleKeysLock;  // Lock to be able to wait for multiple keys (useful when reading using a pattern)
    private final Object queueLock;
    private final Object createEntryLock; // Iterate trough the tupleSpace or to add a new Entry


    public ServerState() {
        this.tupleSpace = new HashMap<>();
        this.tupleSpaceLocks = new HashMap<>();
        this.multipleKeysLock = new Object();
        this.queueLock = new Object();
        this.lastTupleLock = new Object();
        this.createEntryLock = new Object();
        this.lastTuple = new String();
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
        if (!acceptRegex) {
            synchronized (this.createEntryLock) {
                if (!this.tupleSpace.containsKey(query)) {
                    createNewEntry(query, 0);
                }
            }
        }

        // Searches for the match
        for (String key : this.tupleSpace.keySet()) {
            synchronized (this.tupleSpaceLocks.get(key)) {
                if (key.matches(query) && this.tupleSpace.get(key) > 0) {
                    return key;
                }
            }
        }

        // If match not found in the dictionary, check if last tuple matches
        while (true) {
            synchronized (this.lastTupleLock) {
                if (this.lastTuple.matches(query)) {
                    String matchedTuple = this.lastTuple;
                    this.lastTuple = "";
                    return matchedTuple;
                }
            }
            if (acceptRegex) { // If its regex needs to check every put
                synchronized (this.multipleKeysLock) {
                    this.multipleKeysLock.wait();
                }
            } else { // Else just check every put that matches (we can know based on the lock)
                synchronized (this.tupleSpaceLocks.get(query)) {
                    this.tupleSpaceLocks.get(query).wait();
                }
            }
        }
    }

    public void put(String tuple) {

        // Check if there's (or was) already the same tuple
        if (this.tupleSpace.containsKey(tuple)) {   // containsKey method is already lock safe
            // Insert tuple in tupleSpace
            synchronized (this.tupleSpaceLocks.get(tuple)) {
                this.tupleSpace.put(tuple, this.tupleSpace.get(tuple) + 1);
                this.tupleSpaceLocks.get(tuple).notifyAll();
            }
        } else {
            // Insert tuple in tupleSpace updating the structures accordingly
            synchronized (this.createEntryLock) {
                createNewEntry(tuple, 1);
            }
        }

        // Update lastTuple and notify accordingly
        synchronized (this.lastTupleLock) {
            this.lastTuple = tuple;
        }
        
        synchronized (this.queueLock) {
            this.queueLock.notifyAll();
        }

        synchronized (this.multipleKeysLock) {
            this.multipleKeysLock.notifyAll();
        }
    }

    public String read(String pattern) throws InterruptedException {
        return getMatchingTuple(pattern, isRegex(pattern));
    }

    public String take(String query) throws InterruptedException {

        // If query is a specific tuple make sure it is created (to be able to wait for it)
        synchronized (this.createEntryLock) {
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

        for (String key : this.tupleSpace.keySet()) {
            for (int i = 0; i < this.tupleSpace.get(key); i++) {
                allTuples.add(key);
            }
        }
        return allTuples;
    }



    public void enterCriticalSection(String searchPattern) throws InterruptedException {
        synchronized (this.queueLock) {
            // Check if there is a match

            for (String key : this.tupleSpace.keySet()) {
                synchronized (this.tupleSpaceLocks.get(key)) {
                    if (key.matches(searchPattern) && this.tupleSpace.get(key) > 0) {
                        return;
                    }
                }
            }

            // If there is no match, wait for a match
            while (true) {
                synchronized (this.lastTupleLock) {
                    if (this.lastTuple.matches(searchPattern)) {
                        this.lastTuple = new String();
                        break;
                    }
                }
                this.queueLock.wait();
            }
        }
    }
}