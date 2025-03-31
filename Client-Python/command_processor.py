from typing import List

import time
import sys
import grpc
import ClientFrontEnd_pb2_grpc, ClientFrontEnd_pb2

class CommandProcessor:
    SPACE = " "
    BGN_TUPLE = "<"
    END_TUPLE = ">"
    PUT = "put"
    READ = "read"
    TAKE = "take"
    GET_TUPLE_SPACES_STATE = "getTupleSpacesState"
    SLEEP = "sleep"
    EXIT = "exit"

    def __init__(self, client_service, debug_mode):
        self.client_service = client_service
        self.debug_mode = debug_mode

    def debug(self, message):
        if self.debug_mode:
            print("[DEBUG] " + message, file=sys.stderr)

    def parse_input(self):
        exit_flag = False
        while not exit_flag:
            try:
                line = input("> ").strip()
                split = line.split(self.SPACE)
                command = split[0]

                if command == self.PUT:
                    self.put(split)
                elif command == self.READ:
                    self.read(split)
                elif command == self.TAKE:
                    self.take(split)
                elif command == self.GET_TUPLE_SPACES_STATE:
                    self.get_tuple_spaces_state(split)
                elif command == self.SLEEP:
                    time.sleep(int(split[1]))
                elif command == self.EXIT:
                    exit_flag = True
                    self.client_service.shutdown()
                else:
                    self.print_usage()
            except EOFError:
                break

    def put(self, split: List[str]):
        # check if the input is valid
        if not self.input_is_valid(split):
            self.print_usage()
            return

        # get the tuple
        tuple_data = split[1]
        try:
            self.client_service.getStub().putFrontEnd(ClientFrontEnd_pb2
                                                      .PutFrontEndRequest(clientId = self.client_service.getClientId()
                                                                          ,newTuple=tuple_data))
            
            # messages
            self.debug("PUT command sent.")
            print("OK")
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")
        
        print()

    def read(self, split: List[str]):
        # check if the input is valid
        if not self.input_is_valid(split):
            self.print_usage()
            return

        # get the tuple
        tuple_data = split[1]
        try:
            response = self.client_service.getStub().readFrontEnd(ClientFrontEnd_pb2
                                                                  .ReadFrontEndRequest(clientId = self.client_service.getClientId()
                                                                                        ,searchPattern=tuple_data)).result

            # messages
            self.debug("READ command sent.")
            self.debug("(READ RESPONSE) Received: " + str(response))
            print("OK")
            print(response)
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

        print()

    def take(self, split: List[str]):
        # check if the input is valid
        if not self.input_is_valid(split):
            self.print_usage()
            return

        # get the tuple
        tuple_data = split[1]
        try:
            response = self.client_service.getStub().takeFrontEnd(ClientFrontEnd_pb2
                                                                  .TakeFrontEndRequest(clientId=self.client_service.getClientId()
                                                                                        ,searchPattern=tuple_data,)).result

            # messages
            self.debug("TAKE command sent.")
            self.debug("(TAKE RESPONSE) Received: " + str(response))
            print("OK")
            print(response)
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

        print()

    def get_tuple_spaces_state(self, split: List[str]):
        
        if len(split) != 1:
            self.print_usage()
            return

        try:
            response = self.client_service.getStub().getFrontEnd(ClientFrontEnd_pb2
                                                                 .GetFrontEndRequest(clientId=self.client_service.getClientId())).tuple
            
            # messages
            self.debug("getTupleSpacesState command sent.")
            self.debug("(getTupleSpacesState RESPONSE) Received: " + str(response))
            print("OK")
            print(response)
            
        except grpc.RpcError as e:
            print(f"Caught exception with description: {e.details()}")

        print()


    def print_usage(self):
        print("Usage:\n"
              "- put <element[,more_elements]>\n"
              "- read <element[,more_elements]>\n"
              "- take <element[,more_elements]>\n"
              "- getTupleSpacesState\n"
              "- sleep <integer>\n"
              "- exit\n")

    def input_is_valid(self, input_data: List[str]) -> bool:
        if (len(input_data) < 2
                or not input_data[1].startswith(self.BGN_TUPLE)
                or not input_data[1].endswith(self.END_TUPLE)
                or len(input_data) > 2):
            return False
        return True