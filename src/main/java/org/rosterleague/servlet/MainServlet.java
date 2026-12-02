package org.rosterleague.servlet;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import jakarta.inject.Inject;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.*;
import org.rosterleague.common.LeagueDetails;
import org.rosterleague.common.PlayerDetails;
import org.rosterleague.common.Request;
import org.rosterleague.common.TeamDetails;

@WebServlet(name = "mainServlet", value = "/")
public class MainServlet extends HttpServlet {
    @Inject
    Request ejbRequest;

    PrintWriter printer;
    Random random = new Random();

    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/plain");
        printer = response.getWriter();
        try {
            ejbRequest.clearAllEntities();
            insertInfo();

            playLeague("L1", "L2"); // Champions League -> ultima echipa iese
            playLeague("L2", "L3"); // UEFA Super Cup -> ultima echipa iese
            playLeague("L3", null); // FIFA International Cup -> ultima liga
        } catch (Exception ex) {
            printer.println("Caught an exception: " + ex.getClass() + " : " + ex.getMessage());
            ex.printStackTrace(printer);
        }
    }

    private void insertInfo() {
        // 3 ligi
        ejbRequest.createLeague(new LeagueDetails("L1", "Champions League", "Soccer"));
        ejbRequest.createLeague(new LeagueDetails("L2", "UEFA Super Cup", "Soccer"));
        ejbRequest.createLeague(new LeagueDetails("L3", "FIFA International Cup", "Soccer"));

        // 5 echipe, toate pornesc in Champions League
        String[] teamNames = {"Real Madrid", "Barcelona", "Manchester United", "Bayern Munchen", "Juventus"};
        String[] cities = {"Madrid", "Barcelona", "Manchester", "Munchen", "Torino"};

        // 5 jucatori pentru fiecare echipa: P1..P25, salariu aleator 1000-10000
        int playerNumber = 1;
        for (int t = 0; t < teamNames.length; t++) {
            String teamId = "T" + (t + 1);
            ejbRequest.createTeamInLeague(new TeamDetails(teamId, teamNames[t], cities[t]), "L1");

            for (int p = 0; p < 5; p++) {
                String playerId = "P" + playerNumber;
                double salary = 1000 + random.nextInt(9001); // 1000..10000
                ejbRequest.createPlayer(playerId, playerId, "player", salary);
                ejbRequest.addPlayer(playerId, teamId);
                playerNumber++;
            }
        }
    }

    private void playLeague(String leagueId, String nextLeagueId) {
        LeagueDetails league = ejbRequest.getLeague(leagueId);
        List<TeamDetails> teams = ejbRequest.getTeamsOfLeague(leagueId);

        printer.println("========== " + league.getName() + " ==========");

        // fiecare echipa incepe liga cu 0 puncte
        for (TeamDetails team : teams) {
            ejbRequest.resetPoints(team.getId());
        }

        // fiecare echipa joaca o data cu fiecare alta echipa
        for (int i = 0; i < teams.size(); i++) {
            for (int j = i + 1; j < teams.size(); j++) {
                playMatch(teams.get(i), teams.get(j));
            }
        }

        // clasamentul: echipele sortate dupa puncte, descrescator
        List<TeamDetails> standings = new ArrayList<>(teams);
        standings.sort((a, b) -> ejbRequest.getTeamPoints(b.getId()) - ejbRequest.getTeamPoints(a.getId()));

        // primele 3 echipe primesc bonus la salariu pentru fiecare jucator
        int[] bonuses = {30000, 20000, 10000};
        for (int place = 0; place < 3; place++) {
            ejbRequest.raiseSalaryOfTeam(standings.get(place).getId(), bonuses[place]);
        }

        // afisam clasamentul cu jucatorii si salariile
        printer.println();
        printer.println("Standings " + league.getName() + ":");
        for (int place = 0; place < standings.size(); place++) {
            TeamDetails team = standings.get(place);
            int points = ejbRequest.getTeamPoints(team.getId());
            for (PlayerDetails player : ejbRequest.getPlayersOfTeam(team.getId())) {
                printer.println("\"" + league.getName() + "\", place " + (place + 1)
                        + ", \"" + team.getName() + "\" (" + points + " points)"
                        + ", player " + player.getName() + " - salary " + player.getSalary());
            }
        }

        // ultima echipa e eliminata, celelalte trec in liga urmatoare
        if (nextLeagueId != null) {
            TeamDetails last = standings.get(standings.size() - 1);
            printer.println();
            printer.println(last.getName() + " is eliminated.");
            for (int place = 0; place < standings.size() - 1; place++) {
                ejbRequest.moveTeamToLeague(standings.get(place).getId(), nextLeagueId);
            }
        }
        printer.println();
    }

    private void playMatch(TeamDetails teamA, TeamDetails teamB) {
        int goalsA = random.nextInt(6); // 0..5 goluri
        int goalsB = random.nextInt(6);

        int pointsA;
        int pointsB;
        if (goalsA > goalsB) {        // castiga A
            pointsA = 3;
            pointsB = 0;
        } else if (goalsA < goalsB) { // castiga B
            pointsA = 0;
            pointsB = 3;
        } else {                      // egal
            pointsA = 1;
            pointsB = 1;
        }

        ejbRequest.addPointsToTeam(teamA.getId(), pointsA);
        ejbRequest.addPointsToTeam(teamB.getId(), pointsB);

        printer.println("\"" + teamA.getName() + "\":" + pointsA
                + " - \"" + teamB.getName() + "\":" + pointsB
                + " - match:" + goalsA + "-" + goalsB);
    }
}