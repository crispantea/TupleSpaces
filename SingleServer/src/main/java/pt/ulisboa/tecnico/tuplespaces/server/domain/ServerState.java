package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.ArrayList;
import java.util.List;

public class ServerState {

  private List<String> tuples;

  // TODO: Use "synchronized" here ?????
  public ServerState() {
    this.tuples = new ArrayList<String>();
  }

  public synchronized void put(String tuple) {
    tuples.add(tuple);
    notify();
  }

  private synchronized String getMatchingTuple(String pattern) {
    while (true) {
      for (String tuple : this.tuples) {
        if (tuple.matches(pattern)) {
          return tuple;
        }
      }
      
      // Block client until a matching tuple is found
      try {
        wait();
      } catch (Exception e) {
        System.out.println("Error while waiting for a matching tuple: " + e);
        return null;
      }

      // TODO: REMOVE
      // System.out.println("[Leaving wait block] New tuple was added...");
    }
  }

  public String read(String pattern) {
    return getMatchingTuple(pattern);
  }

  public synchronized String take(String pattern) {
    String matching_tuple = getMatchingTuple(pattern);
    
    // Remove matching tuple from list
    this.tuples.remove(matching_tuple);
    
    return matching_tuple;
  }

  public List<String> getTupleSpacesState() {
    return this.tuples;
  }
}
