package axon.restprovider;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.process.call.SubProcessCall;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

// Defines the path how to call the system
@Path("getHRInfo")
public class GetHRInfo {

	// Path indicates how to call this
	@GET
	@Path("/{username}")
	// Example call: http://localhost:8081/designer/api/getHRInfo/Clemens
	// This calls an Axon Ivy subprocess per API and returns result
	@Produces(MediaType.APPLICATION_JSON)
	public Response getInfoFromERP(@PathParam("username") String username) {
		Object userDTO = SubProcessCall.withPath("GetHRInfo")
				.withParam("userName", username)
				.call().get("userDTO");

		if (userDTO == null) {
			Ivy.log().info("No HR info found for user: " + username);
			return Response.status(Status.NOT_FOUND).build();
		}

		Ivy.log().info("Result: " + userDTO);
		return Response.status(Status.OK)
				.entity(userDTO)
				.build();
	}
}
