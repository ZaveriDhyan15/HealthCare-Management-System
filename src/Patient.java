import java.util.*;

public class Patient
{
    int     patientId;
    String  name;
    int     age;
    String  gender;
    String  phone;
    String  email;
    String  address;
    String  bloodGroup;
    String  disease;

    public Patient() {}

    public Patient(int patientId, String name, int age, String gender,
                   String phone, String email, String address,
                   String bloodGroup, String disease)
    {
        this.patientId  = patientId;
        this.name       = name;
        this.age        = age;
        this.gender     = gender;
        this.phone      = phone;
        this.email      = email;
        this.address    = address;
        this.bloodGroup = bloodGroup;
        this.disease    = disease;
    }

    // ---------- pure java helpers (no regex) ----------
    boolean isLetters(String s)
    {
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == ' '))
                return false;
        }
        return true;
    }

    boolean isAllDigits(String s)
    {
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if (c < '0' || c > '9')
                return false;
        }
        return true;
    }

    boolean hasLetter(String s)
    {
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))
                return true;
        }
        return false;
    }

    // Read patient details with validation on every field
    public void read()
    {
        // Use the main Scanner so Register as Patient reads the complete input flow correctly.
        Scanner sc = HealthCareManagement.sc;

        // ----- NAME : letters only, not empty, max 50 -----
        while (true)
        {
            System.out.print("Enter Name        : ");
            name = sc.nextLine().trim();
            if (name.isEmpty())              System.out.println(">> Name cannot be empty or spaces only!");
            else if (name.length() > 50)     System.out.println(">> Name too long! Max 50 characters.");
            else if (!isLetters(name))       System.out.println(">> Name must be a string (letters only)!");
            else break;
        }

        // ----- AGE : 1 to 100 -----
        while (true)
        {
            try
            {
                System.out.print("Enter Age         : ");
                age = Integer.parseInt(sc.nextLine());
                if (age < 1 || age > 100) System.out.println(">> Invalid age! Enter between 1 and 100.");
                else break;
            }
            catch (Exception e)
            {
                System.out.println(">> Age must be a number!");
            }
        }

        // ----- GENDER : Male / Female / Other -----
        while (true)
        {
            System.out.print("Enter Gender      : ");
            gender = sc.nextLine();
            if (gender.equalsIgnoreCase("Male") || gender.equalsIgnoreCase("Female")
                    || gender.equalsIgnoreCase("Other"))
                break;
            else
                System.out.println(">> Invalid gender! Use Male / Female / Other.");
        }

        // ----- PHONE : exactly 10 digits -----
        while (true)
        {
            try
            {
                System.out.print("Enter Phone       : ");
                phone = sc.nextLine();
                if (phone.length() > 10)
                    throw new RuntimeException("Phone number cannot be more than 10 digits!");
                if (!isAllDigits(phone))
                {
                    System.out.println(">> Phone must contain digits only!");
                    continue;
                }
                if (phone.length() != 10)
                {
                    System.out.println(">> Phone must be exactly 10 digits!");
                    continue;
                }
                // CHANGE 1: phone cannot be all zeros
                int zeroCount = 0;
                for (int i = 0; i < phone.length(); i++)
                {
                    if (phone.charAt(i) == '0')
                        zeroCount++;
                }
                if (zeroCount == 10)
                {
                    System.out.println(">> Phone number cannot be all zeros!");
                    continue;
                }
                else
                {
                    // CHANGE 2: all ten digits cannot be the same
                    boolean sameNumber = true;
                    for (int i = 1; i < phone.length(); i++)
                    {
                        if (phone.charAt(i) != phone.charAt(0))
                        {
                            sameNumber = false;
                            break;
                        }
                    }
                    if (sameNumber)
                    {
                        System.out.println(">> Phone number cannot contain the same number 10 times!");
                        continue;
                    }
                    else if (!(phone.charAt(0) == '9' && phone.charAt(1) == '8'))
                    {
                        System.out.println(">> Phone number must start with 98!");
                        continue;
                    }
                    else
                    {
                        // original trailing-zero validation
                        int trailingZeros = 0;
                        for (int i = phone.length() - 1; i >= 0; i--)
                        {
                            if (phone.charAt(i) == '0') trailingZeros++;
                            else break;
                        }
                        if (trailingZeros >= 4)
                        {
                            System.out.println(">> Phone number cannot be a few digits followed by zeros!");
                            continue;
                        }
                        else
                            break;
                    }
                }
            }
            catch (RuntimeException e)
            {
                System.out.println(">> " + e.getMessage());
            }
        }

        // ----- EMAIL : strict basic-Java validation (no regex) -----
        while (true)
        {
            System.out.print("Enter Email       : ");
            email = sc.nextLine();

            if (email.isEmpty())
                System.out.println(">> Email cannot be empty!");
            else if (email.length() > 100)
                System.out.println(">> Email too long! Max 100 characters.");
            else if (!email.equals(email.toLowerCase()))
                System.out.println(">> Email must be in lowercase only!");
            else
            {
                int atCount = 0;
                int dotCount = 0;
                boolean hasSpace = false;

                for (int i = 0; i < email.length(); i++)
                {
                    char c = email.charAt(i);
                    if (c == '@')
                        atCount++;
                    else if (c == '.')
                        dotCount++;
                    else if (c == ' ' || c == '\t')
                        hasSpace = true;
                }

                if (atCount != 1)
                    System.out.println(">> Email must contain exactly one '@'!");
                else if (dotCount != 1)
                    System.out.println(">> Email must contain exactly one dot (.)!");
                else if (hasSpace)
                    System.out.println(">> Email cannot contain spaces!");
                else
                {
                    int atPosition = email.indexOf('@');
                    int dotPosition = email.indexOf('.');
                    boolean validLocalPart = true;
                    boolean validDomainPart = true;

                    for (int i = 0; i < atPosition; i++)
                    {
                        char c = email.charAt(i);
                        if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_'))
                            validLocalPart = false;
                    }

                    for (int i = atPosition + 1; i < dotPosition; i++)
                    {
                        char c = email.charAt(i);
                        if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')))
                            validDomainPart = false;
                    }

                    if (atPosition <= 0)
                        System.out.println(">> Email must contain text before '@'!");
                    else if (dotPosition <= atPosition + 1)
                        System.out.println(">> Email must contain a valid domain after '@'!");
                    else if (!email.endsWith(".com"))
                        System.out.println(">> Email must end with '.com'!");
                    else if (!validLocalPart)
                        System.out.println(">> Email name can contain lowercase letters, digits and underscore only!");
                    else if (!validDomainPart)
                        System.out.println(">> Email domain can contain lowercase letters and digits only!");
                    else
                        break;
                }
            }
        }

        // ----- ADDRESS : not empty, 5-200 chars, must contain letters -----
        while (true)
        {
            System.out.print("Enter Address     : ");
            address = sc.nextLine();
            if (address.isEmpty())            System.out.println(">> Address cannot be empty!");
            else if (address.length() < 5)    System.out.println(">> Address too short! Min 5 characters.");
            else if (address.length() > 50)   System.out.println(">> Address too long! Max 50 characters.");
            else if (!hasLetter(address))     System.out.println(">> Address must contain some letters!");
            else break;
        }

        // ----- BLOOD GROUP : valid set (pure java array check) -----
        String[] validBlood = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
        while (true)
        {
            System.out.print("Enter Blood Group : ");
            bloodGroup = sc.nextLine().toUpperCase();
            boolean ok = false;
            for (int i = 0; i < validBlood.length; i++)
            {
                if (bloodGroup.equals(validBlood[i]))
                {
                    ok = true;
                    break;
                }
            }
            if (ok) break;
            else System.out.println(">> Invalid blood group! e.g. A+, B-, O+, AB+ ...");
        }

        // ----- DISEASE : 1-6 fixed choices and 7 = Other -----
        String[] diseases = {"Diabetes", "Fever", "Fracture", "Asthma", "Arthritis", "Allergy"};
        while (true)
        {
            System.out.println("\n---------- SELECT DISEASE ----------");
            System.out.println(" 1. Diabetes");
            System.out.println(" 2. Fever");
            System.out.println(" 3. Fracture");
            System.out.println(" 4. Asthma");
            System.out.println(" 5. Arthritis");
            System.out.println(" 6. Allergy");
            System.out.println(" 7. Other Disease");
            System.out.println("------------------------------------");
            System.out.print("Enter Disease Choice (1-7): ");

            String choiceInput = sc.nextLine().trim();
            if (!isAllDigits(choiceInput))
                System.out.println(">> Disease choice must be a number!");
            else if (choiceInput.length() != 1)
                System.out.println(">> Enter one number from 1 to 7 only!");
            else
            {
                int choice = Integer.parseInt(choiceInput);
                if (choice >= 1 && choice <= 6)
                {
                    disease = diseases[choice - 1];
                    break;
                }
                else if (choice == 7)
                {
                    System.out.print("Enter Other Disease: ");
                    String otherDisease = sc.nextLine().trim();
                    if (otherDisease.isEmpty())
                        System.out.println(">> Disease cannot be empty!");
                    else if (otherDisease.length() > 100)
                        System.out.println(">> Disease too long! Max 100 characters.");
                    else if (!isLetters(otherDisease))
                        System.out.println(">> Disease must contain letters only!");
                    else if (otherDisease.equalsIgnoreCase("Dead"))
                        System.out.println(">> 'Dead' is not a valid disease! Enter a real disease.");
                    else
                    {
                        disease = otherDisease;
                        // Other Disease is assigned to the common doctor.
                        HealthCareManagement.diseaseMap.put(
                                otherDisease.toLowerCase(), "General Physician");
                        break;
                    }
                }
                else
                    System.out.println(">> Invalid choice! Enter a number from 1 to 7.");
            }
        }
    }

    // Display one patient row
    public void display()
    {
        System.out.printf("%-5d %-15s %-4d %-8s %-13s %-18s %-15s %-6s %-12s%n",
                patientId, name, age, gender, phone, email, address, bloodGroup, disease);
    }
}
