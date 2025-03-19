package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ServerState {
    // Structure to store the tuples (actual data) and respective locks
    private final Map<String, Integer> tupleSpace;
    private final Map<String, Object> tupleSpaceLocks;

    // Lock to be able to wait for multiple keys (useful when reading using a pattern)
    // The only purpose of this lock is to notify (cannot be used to access a critical section)
    private final Object multipleKeysLock;

    // Structure to store the queues to access the critical section and respective locks
    private final Map<String, List<Integer>> queue;
    private final Map<String, Object> queueLocks;

    public ServerState() {
        this.tupleSpace = new HashMap<>();
        this.tupleSpaceLocks = new HashMap<>();
        this.multipleKeysLock = new Object();
        this.queue = new HashMap<>();
        this.queueLocks = new HashMap<>();
    }

    private void createNewEntry(String tuple, int initial_value) {
        this.tupleSpace.put(tuple, initial_value);
        this.tupleSpaceLocks.put(tuple, new Object());
        this.queue.put(tuple, new ArrayList<Integer>());
        this.queueLocks.put(tuple, new Object());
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
        // Check if input is pattern (take does not accept patterns)
        // if (isRegex(pattern)) {
        //     // Throws error
        //     return;
        // }

        // If query is a specific tuple make sure it is created (to be able to wait for it)
        if (!this.tupleSpace.containsKey(query)) {
            createNewEntry(query, 0);
        }

        synchronized (this.tupleSpaceLocks.get(query)) {
            String matching_tuple = getMatchingTuple(query, false);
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
        // If searchPattern is a specific tuple make sure it is created (to be able to use its queue)
        if (!this.tupleSpace.containsKey(searchPattern)) {
            createNewEntry(searchPattern, 0);
        }

        synchronized (this.queueLocks.get(searchPattern)) {
            this.queue.get(searchPattern).add(clientId);
            // System.out.println("************\nAdd to Queue: " + clientId + "\n" + this.queue + "\n*******************");
            
            // Wait for the client's time
            while (!this.queue.get(searchPattern).isEmpty() && this.queue.get(searchPattern).get(0) != clientId) {
                this.queueLocks.get(searchPattern).wait();
            }
        }
    }

    public void exitCriticalSection(int clientId, String searchPattern) {
        synchronized (this.queueLocks.get(searchPattern)) {
            if (!this.queue.get(searchPattern).isEmpty() && this.queue.get(searchPattern).get(0) == clientId) {
                this.queue.get(searchPattern).remove(0);
                // System.out.println("************\nRemove from Queue: " + clientId + "\n" + this.queue + "\n*******************");
                this.queueLocks.get(searchPattern).notifyAll();
            }
        }
    }
}
