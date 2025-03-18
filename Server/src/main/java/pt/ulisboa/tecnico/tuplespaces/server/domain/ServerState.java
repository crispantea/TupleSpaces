package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.*;

public class ServerState {

  private List<String> tuples;
  private Queue<Integer> queue;
  private final Object tupleLock = new Object();
  private final Object queueLock = new Object();

  public ServerState() {
    this.tuples = new ArrayList<>();
    this.queue = new LinkedList<>();
  }

  public void put(String tuple) {
    synchronized (tupleLock) {
      tuples.add(tuple);
      tupleLock.notifyAll();
    }
  }

  private String getMatchingTuple(String pattern) throws InterruptedException {
    synchronized (tupleLock) {
      while (true) {
        for (String tuple : this.tuples) {
          if (tuple.matches(pattern)) {
            return tuple;
          }
        }
        tupleLock.wait();
      }
    }
  }

  public String read(String pattern) throws InterruptedException {
    return getMatchingTuple(pattern);
  }

  public String take(String pattern) throws InterruptedException {
    synchronized (tupleLock) {
      String matching_tuple = getMatchingTuple(pattern);
      this.tuples.remove(matching_tuple);
      return matching_tuple;
    }
  }

  public List<String> getTupleSpacesState() {
    synchronized (tupleLock) {
      return this.tuples;
    }
  }

  public void enterCriticalSection(int clientId) throws InterruptedException {
    synchronized (queueLock) {
      queue.add(clientId);
      // System.out.println("************\nAdd to Queue: " + clientId + "\n" + this.queue + "\n*******************");
      while (!queue.isEmpty() && queue.peek() != clientId) {
        queueLock.wait();
      }
    }
  }

  public void exitCriticalSection(int clientId) {
    synchronized (queueLock) {
      if (!queue.isEmpty() && queue.peek() == clientId) {
        queue.poll();
        // System.out.println("************\nRemove from Queue: " + clientId + "\n" + this.queue + "\n*******************");
        queueLock.notifyAll();
      }
    }
  }
}
