import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;


public class Client {
	DatagramSocket socket;
	static final int RETRY_LIMIT = 4;	/* 
	 * UTILITY METHODS PROVIDED FOR YOU 
	 * Do NOT edit the following functions:
	 *      exitErr
	 *      checksum
	 *      checkFile
	 *      isCorrupted  
	 *      
	 */

	/* exit unimplemented method */
	public void exitErr(String msg) {
		System.out.println("Error: " + msg);
		System.exit(0);
	}	

	/* calculate the segment checksum by adding the payload */
	public int checksum(String content, Boolean corrupted)
	{
		if (!corrupted)  
		{
			int i; 
			int sum = 0;
			for (i = 0; i < content.length(); i++)
				sum += (int)content.charAt(i);
			return sum;
		}
		return 0;
	}


	/* check if the input file does exist */
	File checkFile(String fileName)
	{
		File file = new File(fileName);
		if(!file.exists()) {
			System.out.println("SENDER: File does not exists"); 
			System.out.println("SENDER: Exit .."); 
			System.exit(0);
		}
		return file;
	}


	/* 
	 * returns true with the given probability 
	 * 
	 * The result can be passed to the checksum function to "corrupt" a 
	 * checksum with the given probability to simulate network errors in 
	 * file transfer 
	 */
	public boolean isCorrupted(float prob)
	{ 
		double randomValue = Math.random();   
		return randomValue <= prob; 
	}



	/*
	 * The main method for the client.
	 * Do NOT change anything in this method.
	 *
	 * Only specify one transfer mode. That is, either nm or wt
	 */

	public static void main(String[] args) throws IOException, InterruptedException {
		if (args.length < 5) {
			System.err.println("Usage: java Client <host name> <port number> <input file name> <output file name> <nm|wt>");
			System.err.println("host name: is server IP address (e.g. 127.0.0.1) ");
			System.err.println("port number: is a positive number in the range 1025 to 65535");
			System.err.println("input file name: is the file to send");
			System.err.println("output file name: is the name of the output file");
			System.err.println("nm selects normal transfer|wt selects transfer with time out");
			System.exit(1);
		}

		Client client = new Client();
		String hostName = args[0];
		int portNumber = Integer.parseInt(args[1]);
		InetAddress ip = InetAddress.getByName(hostName);
		File file = client.checkFile(args[2]);
		String outputFile =  args[3];
		System.out.println ("----------------------------------------------------");
		System.out.println ("SENDER: File "+ args[2] +" exists  " );
		System.out.println ("----------------------------------------------------");
		System.out.println ("----------------------------------------------------");
		String choice=args[4];
		float loss = 0;
		Scanner sc=new Scanner(System.in);  


		System.out.println ("SENDER: Sending meta data");
		client.sendMetaData(portNumber, ip, file, outputFile); 

		if (choice.equalsIgnoreCase("wt")) {
			System.out.println("Enter the probability of a corrupted checksum (between 0 and 1): ");
			loss = sc.nextFloat();
		} 

		System.out.println("------------------------------------------------------------------");
		System.out.println("------------------------------------------------------------------");
		switch(choice)
		{
		case "nm":
			client.sendFileNormal (portNumber, ip, file);
			break;

		case "wt": 
			client.sendFileWithTimeOut(portNumber, ip, file, loss);
			break; 
		default:
			System.out.println("Error! mode is not recognised");
		} 


		System.out.println("SENDER: File is sent\n");
		sc.close(); 
	}


	/*
	 * THE THREE METHODS THAT YOU HAVE TO IMPLEMENT FOR PART 1 and PART 2
	 * 
	 * Do not change any method signatures 
	 */

	/* TODO: send metadata (file size and file name to create) to the server 
	 * outputFile: is the name of the file that the server will create
	*/
	public void sendMetaData(int portNumber, InetAddress IPAddress, File file, String outputFile) {
		long filelength = file.length();
		int filesize = (int)filelength;
		MetaData metaData = new MetaData();
		metaData.setName(outputFile);
		metaData.setSize(filesize);
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		try{
			ObjectOutputStream objectStream = new ObjectOutputStream(outputStream);
			objectStream.writeObject(metaData);
			byte[] data = outputStream.toByteArray();
			DatagramPacket sendPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);
			socket = new DatagramSocket();
			socket.send(sendPacket);
		}
		catch (IOException e ){
			System.out.println("Error occured");
		}
		



		//exitErr("sendMetaData is not implemented");
	}

	public void sendSegmentNormal(int portNumber, InetAddress IPAddress, char[] buffer, int sq) {
		System.out.println("Buffer Arrived " + Arrays.toString(buffer));
		String payload = "";
		for (int i = 0; i < buffer.length; i++) payload += buffer[i];
		System.out.println("Payload is " + payload);
		Segment segment = new Segment();
		segment.setPayLoad(payload);
		segment.setType(SegmentType.Data);
		segment.setChecksum(checksum(payload, false));
		segment.setSq(sq);
		segment.setSize(payload.length());
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		try {
			ObjectOutputStream objectOutputStream = new ObjectOutputStream(outputStream);
			objectOutputStream.writeObject(segment);
			byte[] data = outputStream.toByteArray();
			DatagramPacket sentPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);
			socket = new DatagramSocket();
			socket.send(sentPacket);
			System.out.println("Sent segment to server");
			receiveAck(segment);

		} catch (IOException e) {
			System.out.println("An error occurred sending the segment");
		}


	}
	public boolean receiveAck(Segment segment){
		System.out.println("In receive");
		boolean ack_got = false;
		try {
			byte[] incoming = new byte[1024];
			DatagramPacket acknowledge = new DatagramPacket(incoming, incoming.length);
			socket.receive(acknowledge);
			byte[] data = acknowledge.getData();
			ByteArrayInputStream in = new ByteArrayInputStream(data);
			ObjectInputStream is = new ObjectInputStream(in);
			Segment ack = (Segment) is.readObject();
			if ((ack.getSq() == segment.getSq()) && (ack.getType() == SegmentType.Ack)){
				ack_got = true;
				System.out.println("Ack got");
			}
		} catch (SocketException e) {
			System.out.println("Trouble receiving ACK from server successfully");;
		}
		catch (IOException e){
			System.out.println("IO Exception Occurred");
		}
		catch (ClassNotFoundException e){
			System.out.println("Class not found exception occured");
		}
		return ack_got;
	}

	public int sqSwitch(int sq){
		if (sq ==0){
			sq =1;
		}
		else{
			sq = 0;
		}
		return sq;
	}

	public ArrayList<char[]> fileReadIn(File file) {  //Method to read contents of a file then return it
		char[] full = new char[((int) file.length())];  // Create an array of characters
		try {
			FileInputStream fi = new FileInputStream(file);  //Open file in the file output stream
			byte[] bytes = new byte[(int) file.length()];
			fi.read(bytes);
			for (int i = 0; i < bytes.length; i++) full[i] = (char) bytes[i];
		} catch (FileNotFoundException ex) {
			System.out.println("File specified not found");
			throw new RuntimeException(ex);
		} catch (IOException ex) {
			System.out.println("IO Exception occured");
		}
		long filesize = file.length();  //Get length of the file
		int remaining = (int) filesize;  //Cast to int
		System.out.println(Arrays.toString(full));  // Print to console to ensure the file is read in correctly
		//Goal, read in 4 bytes in a row, then break new buffer and go again
		int count = 0;
		int sq = 0;
		ArrayList<char[]> payloads = new ArrayList<>();
		while (remaining > 0) {
			//idea: take away each time from remaining
			if (remaining >= 4) {
				char[] buffer = new char[4];
				for (int j = 0; j < 4; j++) {
					buffer[j] = full[count];
					System.out.println("buffer is: "+ Arrays.toString(buffer));
					count += 1;
					System.out.println("Payload array is: "+ payloads.toString());
				}
				payloads.add(buffer);
				System.out.println(buffer);
				remaining -= 4;
			}
			if (remaining < 4) {
				char[] buffer = new char[remaining];
				for (int k = 0; k < remaining; k++) {
					buffer[k] = full[count];
					count += 1;
					System.out.println("Buffer is ending :"+ Arrays.toString(buffer));
				}
				payloads.add(buffer);
				remaining = 0;


			}
		}
		return payloads;
	}
		/* TODO: Send the file to the server without corruption*/
	public void sendFileNormal(int portNumber, InetAddress IPAddress, File file) {
		//each segment has a payload of up to 4 bytes
		//for each received segment, the server validates the checksum and sends an ACK

		ArrayList<char[]> payloads = fileReadIn(file);
		int sq = 0;
		for (int i = 0; i < payloads.size(); i++) {
			char[] buffer = payloads.get(i);
			String payload = "";
			for (int j = 0; j < buffer.length; j++) payload += buffer[j];
			System.out.println("Payload is " + payload);
			Segment segment = new Segment();
			segment.setPayLoad(payload);
			segment.setType(SegmentType.Data);
			segment.setChecksum(checksum(payload, false));
			segment.setSq(sq);
			segment.setSize(payload.length());
			ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
			try {
				ObjectOutputStream objectOutputStream = new ObjectOutputStream(outputStream);
				objectOutputStream.writeObject(segment);
				byte[] data = outputStream.toByteArray();
				DatagramPacket sentPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);
				socket = new DatagramSocket();
				socket.send(sentPacket);
				System.out.println("Sent segment to server");
				receiveAck(segment);

			} catch (IOException e) {
				System.out.println("An error occurred sending the segment");
			}
			sq = sqSwitch(sq);
		}
	}

//		long filesize = file.length();  //Get length of the file
//		int remaining = (int) filesize;  //Cast to int
//		char[] full = fileReadIn(file);  // Read the file in using helper method
//		System.out.println(Arrays.toString(full));  // Print to console to ensure the file is read in correctly
//		//Goal, read in 4 bytes in a row, then break new buffer and go again
//		int count = 0;
//		int sq = 0;
//		while (remaining > 0) {
//			//idea: take away each time from remaining
//			if (remaining >= 4) {
//				char[] buffer = new char[4];
//				for (int j = 0; j < 4; j++) {
//					buffer[j] = full[count];
//					count += 1;
//				}
//				System.out.println(buffer);
//				remaining -= 4;
//				sendSegmentNormal(portNumber, IPAddress, buffer, sq);
//				sq = sqSwitch(sq);
//
//			}
//			if (remaining < 4) {
//				char[] buffer = new char[remaining];
//				for (int k = 0; k < remaining; k++) {
//					buffer[k] = full[count];
//					count += 1;
//				}
//				remaining = 0;
//				sendSegmentNormal(portNumber, IPAddress, buffer, sq);
//				sq = sqSwitch(sq);
//			}
//		}


	public void sendSegmentTimeout(int portNumber, InetAddress IPAddress, char[] buffer, int sq , float loss) {
		System.out.println("Buffer Arrived " + Arrays.toString(buffer));
		String payload = "";
		for (char c : buffer) payload += c;
		System.out.println("Payload is " + payload);
		Segment segment = new Segment();
		segment.setPayLoad(payload);
		segment.setType(SegmentType.Data);
		segment.setChecksum(checksum(payload, isCorrupted(loss)));
		segment.setSq(sq);
		segment.setSize(payload.length());
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		try {
			ObjectOutputStream objectOutputStream = new ObjectOutputStream(outputStream);
			objectOutputStream.writeObject(segment);
			byte[] data = outputStream.toByteArray();
			DatagramPacket sentPacket = new DatagramPacket(data, data.length, IPAddress, portNumber);
			socket = new DatagramSocket();
			socket.send(sentPacket);
			System.out.println("Sent segment to server");
			receiveAck(segment);

		} catch (IOException e) {
			System.out.println("An error occurred sending the segment");
		}
	}



		/* TODO: This function is essentially the same as the sendFileNormal function
	 *      except that it resends data segments if no ACK for a segment is 
	 *      received from the server.*/
	public void sendFileWithTimeOut(int portNumber, InetAddress IPAddress, File file, float loss) {
		System.out.println("Unimplented");
//		long filesize = file.length();
//		int remaining = (int) filesize;
//		 full = fileReadIn(file);
//		System.out.println(Arrays.toString(full));
//		//Goal, read in 4 bytes in a row, then break new buffer and go again
//		int count = 0;
//		int sq = 0;
//		while (remaining > 0) {
//			//idea: take away each time from remaining
//			if (remaining >= 4) {
//				char[] buffer = new char[4];
//				for (int j = 0; j < 4; j++) {
//					buffer[j] = full[count];
//					count += 1;
//				}
//				System.out.println(buffer);
//				remaining -= 4;
//				sendSegmentTimeout(portNumber, IPAddress,  buffer, sq, loss);
//				sq = sqSwitch(sq);
//
//			}
//			if (remaining < 4) {
//				char[] buffer = new char[remaining];
//				for (int k = 0; k < remaining; k++) {
//					buffer[k] = full[count];
//					count += 1;
//				}
//				remaining = 0;
//				sendSegmentTimeout(portNumber, IPAddress, buffer, sq,loss);
//				sq = sqSwitch(sq);
//			}
//		}
	} 


}