import ch.ivyteam.ivy.environment.Ivy;

public class MyServiceClass {
    public String addPostfix(String txt, String postfix) {

        //Calling Axon Ivy API from my Java Class
        Ivy.log().info("Adding postfix: (java) " + postfix + " to text: " + txt);

        return txt + postfix;
    }

}
