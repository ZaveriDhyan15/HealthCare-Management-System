import java.sql.*;

public class DBConnection
{
    static String url  = "jdbc:mysql://localhost:3306/healthcare_db";
    public static Connection con;

    static   // runs automatically when DBConnection is first used (NOT a method)
    {
        try
        {
            con = DriverManager.getConnection(url, "root","");
            if (con != null)
                System.out.println("Connection Done....");
            else
                System.out.println("Connection Failed....");
        }
        catch (Exception e)
        {
            con = null;
            System.out.println("Connection Failed");
        }
    }
}
