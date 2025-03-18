package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.*;

public class ServerState {

  private final int numPartitions;
  private final List<List<String>> tupleSpace;
  private final List<List<Integer>> queue;
  private final List<Object> queueLocks;
  private final List<Object> tupleSpaceLocks;

  public ServerState(int numPartitions) {
    this.numPartitions = numPartitions;
    this.tupleSpace = new ArrayList<>(numPartitions);
    this.queue = new ArrayList<>(numPartitions);
    this.queueLocks = new ArrayList<>(numPartitions);
    this.tupleSpaceLocks = new ArrayList<>(numPartitions);

    for (int i = 0; i < numPartitions; i++) {
      tupleSpace.add(new ArrayList<>());
      queue.add(new ArrayList<>());
      queueLocks.add(new Object());
      tupleSpaceLocks.add(new Object());
    }
  }
 
  private int getShardIndex(String item) {
    return (item.hashCode() & Integer.MAX_VALUE) % numPartitions;
  }

  public void put(String tuple) {
    int index = getShardIndex(tuple);
    synchronized (this.tupleSpaceLocks.get(index)) {
      this.tupleSpace.get(index).add(tuple);
      this.tupleSpaceLocks.get(index).notifyAll();
    }
  }

  private String getMatchingTuple(String pattern, boolean acceptRegex) throws InterruptedException {
    int index = getShardIndex(pattern);
    synchronized (this.tupleSpaceLocks.get(index)) {
      while (true) {
        for (String tuple : this.tupleSpace.get(index)) {
          System.out.println("TUPLE: " + tuple + "%nPATTERN: " + pattern + "%nRESULT: " + tuple.matches(pattern));
          if ((acceptRegex && tuple.matches(pattern)) ||
              (!acceptRegex && tuple.equals(pattern))) {
            return tuple;
          }
        }
        this.tupleSpaceLocks.get(index).wait();
      }
    }
  }

  public String read(String pattern) throws InterruptedException {
    System.out.println("READDD");
    return getMatchingTuple(pattern, true);
  }

  public String take(String pattern) throws InterruptedException {
    int index = getShardIndex(pattern);
    synchronized (this.tupleSpaceLocks.get(index)) {
      String matching_tuple = getMatchingTuple(pattern, false);
      this.tupleSpace.get(index).remove(matching_tuple);
      return matching_tuple;
    }
  }

  public List<String> getTupleSpacesState() {
    List<String> allTuples = new ArrayList<>();
    for (int i = 0; i < this.numPartitions; i++) {
      synchronized (this.tupleSpaceLocks.get(i)) {
        allTuples.addAll(this.tupleSpace.get(i));
      }
    }
    return allTuples;
  }

  public void enterCriticalSection(int clientId, String searchPattern) throws InterruptedException {
    int index = getShardIndex(searchPattern);
    synchronized (this.queueLocks.get(index)) {
      queue.get(index).add(clientId);
      // System.out.println("************\nAdd to Queue: " + clientId + "\n" + this.queue + "\n*******************");
      while (!queue.get(index).isEmpty() && queue.get(index).get(0) != clientId) {
        queueLocks.get(index).wait();
      }
    }
  }

  public void exitCriticalSection(int clientId, String searchPattern) {
    int index = getShardIndex(searchPattern);
    synchronized (this.queueLocks.get(index)) {
      if (!queue.get(index).isEmpty() && queue.get(index).get(0) != clientId) {
        queue.get(index).remove(0);
        // System.out.println("************\nRemove from Queue: " + clientId + "\n" + this.queue + "\n*******************");
        queueLocks.get(index).notifyAll();
      }
    }
  }
}
