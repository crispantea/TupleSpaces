package pt.ulisboa.tecnico.tuplespaces.client;

import java.util.Arrays;
import java.util.Scanner;

import io.grpc.StatusRuntimeException;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndOuterClass.PutFrontEndRequest;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndOuterClass.ReadFrontEndRequest;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndOuterClass.TakeFrontEndRequest;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndOuterClass.GetFrontEndRequest;
import pt.ulisboa.tecnico.tuplespaces.client.grpc.ClientService;

public class CommandProcessor {

    private static final String SPACE = " ";
    private static final String BGN_TUPLE = "<";
    private static final String END_TUPLE = ">";
    private static final String PUT = "put";
    private static final String READ = "read";
    private static final String TAKE = "take";
    private static final String SLEEP = "sleep";
    private static final String EXIT = "exit";
    private static final String GET_TUPLE_SPACES_STATE = "getTupleSpacesState";

    private final ClientService clientService;
    private final boolean debug_mode;

    public CommandProcessor(ClientService clientService, boolean debug_mode) {
        this.clientService = clientService;
        this.debug_mode = debug_mode;
    }

    private void debug(String message) {
        if (this.debug_mode) {
            System.err.println("[DEBUG] " + message);
        }
    }

    void parseInput() {

        Scanner scanner = new Scanner(System.in);
        boolean exit = false;

        while (!exit) {
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            String[] split = line.split(SPACE);
             switch (split[0]) {
                case PUT:
                    this.put(split);
                    break;

                case READ:
                    this.read(split);
                    break;

                case TAKE:
                    this.take(split);
                    break;

                case GET_TUPLE_SPACES_STATE:
                    this.getTupleSpacesState(split);
                    break;

                case SLEEP:
                    this.sleep(split);
                    break;

                case EXIT:
                    exit = true;
                    clientService.shutdown();
                    break;

                default:
                    this.printUsage();
                    break;
             }
        }
        scanner.close();
    }

    private void put(String[] split){
        // check if input is valid
        if (!this.inputIsValid(split)) {
            this.printUsage();
            return;
        }
        
        String tuple = split[1];

        PutFrontEndRequest request = PutFrontEndRequest.newBuilder()
                                                       .setNewTuple(tuple)
                                                       .setClientId(clientService.getClientId()).build();

        // execute command
        try {
            if(split.length != 2) {
                String delays = getDelays(split);
                clientService.getBlockingStubWithHeaderInterceptor(delays).putFrontEnd(request);
            }
            else
                clientService.getBlockingStub().putFrontEnd(request);
                
            debug("PUT command sent.");
            System.out.println("OK");
        } catch (StatusRuntimeException e) {
            System.out.println("Caught exception with description: " + 
            e.getStatus().getDescription() + "\nAnd with code: " + e.getStatus().getCode());
        }
        System.out.println();
    }

    private void read(String[] split){
        // check if input is valid
        if (!this.inputIsValid(split)) {
            this.printUsage();
            return;
        }
        
        String tuple = split[1];

        ReadFrontEndRequest request = ReadFrontEndRequest.newBuilder()
                                                         .setSearchPattern(tuple)
                                                         .setClientId(clientService.getClientId()).build();

        // execute command
        try {
            String response;
            if(split.length != 2) {
                String delays = getDelays(split);
                response = clientService.getBlockingStubWithHeaderInterceptor(delays).readFrontEnd(request).getResult();
            }
            else
                response = clientService.getBlockingStub().readFrontEnd(request).getResult();

            debug("READ command sent.");
            debug("(READ RESPONSE) Received: " + response);
            System.out.println("OK");
            System.out.println(response);
        } catch (StatusRuntimeException e) {
            System.out.println("Caught exception with description: " + 
            e.getStatus().getDescription() + "\nAnd with code: " + e.getStatus().getCode());
        }
        System.out.println();
    }

    private void take(String[] split){
         // check if input is valid
        if (!this.inputIsValid(split)) {
            this.printUsage();
            return;
        }
        
        String tuple = split[1];
        
        TakeFrontEndRequest request = TakeFrontEndRequest.newBuilder()
                                                         .setClientId(clientService.getClientId())
                                                         .setSearchPattern(tuple)
                                                         .build();

        // execute command
        try {
            String response; 
            if(split.length != 2) {
                String delays = getDelays(split);
                response = clientService.getBlockingStubWithHeaderInterceptor(delays).takeFrontEnd(request).getResult();
            }
            else
                response = clientService.getBlockingStub().takeFrontEnd(request).getResult();

            debug("TAKE command sent.");
            debug("(TAKE RESPONSE) Received: " + response);
            System.out.println("OK");
            System.out.println(response);
        } catch (StatusRuntimeException e) {
            System.out.println("Caught exception with description: " + 
            e.getStatus().getDescription() + "\nAnd with code: " + e.getStatus().getCode());
        }
        System.out.println();
    }

    private void getTupleSpacesState(String[] split){

        if(split.length != 1) {
            this.printUsage();
            return;
        }

        GetFrontEndRequest request = GetFrontEndRequest.newBuilder()
                                                       .setClientId(clientService.getClientId()).build();

        // execute command
        try {
            String response[] = clientService.getBlockingStub().getFrontEnd(request).getTupleList().toArray(new String[0]);
            debug("getTupleSpacesState command sent.");
            debug("(getTupleSpacesState RESPONSE) Received: " + Arrays.toString(response));
            System.out.println("OK");
            System.out.println(Arrays.toString(response));
        } catch (StatusRuntimeException e) {
            System.out.println("Caught exception with description: " + 
            e.getStatus().getDescription() + "\nAnd with code: " + e.getStatus().getCode());
        }
        System.out.println();
    }

    private void sleep(String[] split) {
        if (split.length != 2){
            this.printUsage();
            return;
        }
        Integer time;

      // checks if input String can be parsed as an Integer
        try {
            time = Integer.parseInt(split[1]);
        } catch (NumberFormatException e) {
            this.printUsage();
            return;
        }

        try {
            Thread.sleep(time*1000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private void printUsage() {
        System.out.println("Usage:\n" +
                "- put <element[,more_elements]> [delay_1 delay_2 delay_3]\n" +
                "- read <element[,more_elements]> [delay_1 delay_2 delay_3]\n" +
                "- take <element[,more_elements]> [delay_1 delay_2 delay_3]\n" +
                "- getTupleSpacesState\n" +
                "- sleep <integer>\n" +
                "- exit\n");
    }

    private boolean inputIsValid(String[] input){
        // The input has a length of 2 when no delays are sent and a length of 
        // 5 when delays are sent.
        if ((input.length != 2 && input.length != 5) 
            ||
            !input[1].substring(0,1).equals(BGN_TUPLE) 
            || 
            !input[1].endsWith(END_TUPLE)
            ) {
            return false;
        }
    
        if(input.length == 5) {
            //verify if input delays are digits
            for (int i = 2; i < input.length; i++) {
                if (!input[i].matches("\\d+")) {
                    return false;
                }
            }
        }
        return true;
    }

    private String getDelays(String[] input) { 
        return input[2] + "," + input[3] + "," + input[4];
      }
}
