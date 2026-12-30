package android.content.pm;

import androidx.annotation.RequiresApi;

import java.util.List;

@RequiresApi(37)
public final class PackageInfoList extends ParceledListSlice<PackageInfo> {
    public PackageInfoList(List<PackageInfo> list) {
        super(list);
    }
}
