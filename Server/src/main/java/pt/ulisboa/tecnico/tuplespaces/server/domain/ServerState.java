package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.ArrayList;
import java.util.List;

public class ServerState {

  private List<String> tuples;

  public ServerState() {
    this.tuples = new ArrayList<String>();
  }

  public synchronized void put(String tuple) {
    tuples.add(tuple);
    notifyAll();
  }

  private synchronized String getMatchingTuple(String pattern, boolean match_regex) throws InterruptedException  {
    while (true) {
      for (String tuple : this.tuples) {
        if (match_regex && tuple.matches(pattern)) {
          return tuple;
        } else if (!match_regex && tuple.equals(pattern)) {
          return tuple;
        }
      }

      // Block client until a matching tuple is found
      try {
        wait();
      } catch (InterruptedException e) {
        throw new InterruptedException();
      }
    }
  }


  // There's no need for a try-catch block in the read and take functions because the 
  //'throws' declaration is enough to propagate the exception to the calling functions.

  public String read(String pattern) throws InterruptedException{
    return getMatchingTuple(pattern, true);
  }

  public synchronized String take(String pattern) throws InterruptedException {
      String matching_tuple = getMatchingTuple(pattern, false);
      this.tuples.remove(matching_tuple);
      return matching_tuple;
  }

  public List<String> getTupleSpacesState() {
    return this.tuples;
  }
}

