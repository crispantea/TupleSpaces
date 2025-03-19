import grpc
import sys

sys.path.insert(1, '../Contract/target/generated-sources/protobuf/python')

import ClientFrontEnd_pb2_grpc


class ClientService:

    def __init__(self, host_port: str, client_id: int):
        self.id = client_id
        self.channel = grpc.insecure_channel(host_port)
        self.stub = ClientFrontEnd_pb2_grpc.ClientFrontEndStub(self.channel)
        
    def getClientId(self):
        return self.id

    def getStub(self):
        return self.stub
    

    def shutdown(self):
        self.channel.close()