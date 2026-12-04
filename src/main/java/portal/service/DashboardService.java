package portal.service;

import portal.dao.DashboardDao;
import portal.model.PortalUser;

import java.sql.SQLException;
import java.util.Map;

public final class DashboardService {
    private final DashboardDao dashboardDao;
    public DashboardService(DashboardDao dashboardDao) { this.dashboardDao = dashboardDao; }
    public DashboardDao.TableData load(String section, PortalUser user) throws SQLException {
        if (user == null) throw new IllegalArgumentException("Sign in before opening a dashboard.");
        if (!user.getDashboardSections().contains(section)) throw new IllegalArgumentException("Your role cannot access this section.");
        return dashboardDao.load(section, user);
    }
    public void perform(String section,String action,PortalUser user,Map<String,String> values) throws SQLException {
        if(user==null) throw new IllegalArgumentException("Sign in before changing portal data.");
        if(!user.getDashboardSections().contains(section)) throw new IllegalArgumentException("Your role cannot access this section.");
        dashboardDao.perform(section,action,user,values);
    }
}
