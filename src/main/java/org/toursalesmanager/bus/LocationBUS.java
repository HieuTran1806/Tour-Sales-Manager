package org.toursalesmanager.bus;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.toursalesmanager.dao.LocationDAO;
import org.toursalesmanager.dto.LocationDTO;
import org.toursalesmanager.enums.LocationDeleteResult;
import java.util.ArrayList;

@FieldDefaults(level = AccessLevel.PRIVATE)
public class LocationBUS {
    ArrayList<LocationDTO> ds;
    LocationDAO dao=new LocationDAO();

    public LocationBUS(){
        if(ds==null){
            ds=dao.getAllLocations();
        }
    }
    public ArrayList<LocationDTO> getAllLocations(){
        return dao.getAllLocations();
    }

    public String getNextLocationId() {
        return dao.getNextLocationId();
    }

    public boolean timDiaDiem(LocationDTO dd){
        for(LocationDTO d:ds){
            if(d.getIdLocation().equals(dd.getIdLocation())){
                return true;
            }
        }
        return false;
    }

    public LocationDTO timDiaDiemTheoMa(String maDiaDiem){
        for(LocationDTO dd : ds){
            if(dd.getIdLocation().trim().equalsIgnoreCase(maDiaDiem))
                return dd;
        }
        return null;
    }

    public boolean themDiaDiem(LocationDTO dd){
        if(timDiaDiem(dd)){
            return false;
        }

        if (!dao.themDiaDiem(dd)) {
            return false;
        }
        ds.add(dd);
        return true;
    }

    public LocationDeleteResult xoaDiaDiem(LocationDTO dd){
        LocationDeleteResult result = dao.xoaDiaDiem(dd);
        if (result == LocationDeleteResult.DELETED) {
            ds.removeIf(location ->
                    location.getIdLocation().equalsIgnoreCase(dd.getIdLocation()));
        }
        return result;
    }

    public boolean suaDiaDiem(LocationDTO dd, String maDiaDiem){
        for(int i=0;i<ds.size();i++){
            if(ds.get(i).getIdLocation().equals(maDiaDiem)){
                ds.set(i, dd);
            }
        }

        return dao.suaDiaDiem(dd);
    }

    public ArrayList<LocationDTO> getDstheongay(java.util.Date ngay){
        if(ngay==null){
            return null;
        }
        return dao.getDstheongay(ngay);
    }

    public ArrayList<LocationDTO> getDsTheoDiachi(String DiaChi){
        if(DiaChi.isEmpty()){
            return null;
        }
        return dao.getDstheoDiaChi(DiaChi);
    }

    public ArrayList<LocationDTO> getDsTheoQuocGia(String quocgia){
        if(quocgia.isEmpty()){
            return null;
        }
        return dao.getDstheoQuocGia(quocgia);
    }
}