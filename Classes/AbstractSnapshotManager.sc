// This class is designed to be inherited by other classes to add snapshot functionality
// The subclass only has to define the prRestoreSnapshot method which receives a dictionary of key-values
// TODO: Snap shot saving and preset saving in same way
AbstractSnapshotManager {
    var <snapshots, <snapshotInterpFrom, <snapshotInterpTo, <snapshotName, <changeCallback;

    changed {
        if(changeCallback.notNil) {
            changeCallback.value(this);
        }
    }

    changeCallback_ { |newFunc|
        changeCallback = newFunc;
    }

    getSnapshotNames {
        ^snapshots.keys.asArray;
    }

    setCurrentSnapshotName{|newName|
        snapshotName = newName.asSymbol;
        this.changed();
    }

    getCurrentSnapshotName{
        ^snapshotName;
    }

    snapshot{|name|
        var paramsDict = this.prAsParamsDict();
        name = name ? snapshotName ?? {Date.getDate.stamp};
        snapshots.put(name, paramsDict.copy());
        this.changed();
    }

    removeSnapshot{|name|
        snapshots.removeAt(name);
        this.changed();
    }

    restoreSnapshot{|name|
        var snapshot;
        name = name ? snapshotName;
        snapshot = snapshots[name];
        if(snapshot.isNil) {
            "%: No snapshot found with name %".format(this.class.name, name).error;
        } {
            this.prRestoreSnapshot(snapshot)
        };

        this.changed();
    }

    setSnapshotInterpFrom{|name|
        if(name.notNil && this.snapshots.keys.asArray.contains(name), {
            snapshotInterpFrom = name.asSymbol;
            this.changed();
        },{
            "Could not find snapshot name %".format(name).warn
        })
    }

    setSnapshotInterpTo{|name|
        if(name.notNil&& this.snapshots.keys.asArray.contains(name), {
            snapshotInterpTo = name.asSymbol;
            this.changed();
        }, {
            "Could not find snapshot name %".format(name).warn
        })
    }

    // As opposed to the one below, this uses the built in snapshot names set.
    interpolate{|amount|
        this.interpolateSnapshots(this.snapshotInterpFrom, this.snapshotInterpTo, amount)
    }

    interpolateSnapshots{|name1, name2, alpha|
        var snapshot1 = snapshots[name1];
        var snapshot2 = snapshots[name2];
        var interpolatedSnapshot = IdentityDictionary.new();

        if(snapshot1.isNil) {
            "%: No snapshot found with name %".format(this.class.name, name1).error;
            ^this;
        };

        if(snapshot2.isNil) {
            "%: No snapshot found with name %".format(this.class.name, name2).error;
            ^this;
        };

        snapshot1.keysValuesDo{ |key, value1|
            var value2 = snapshot2[key];
            if(value2.notNil) {
                interpolatedSnapshot.put(key, value1.blend(value2, alpha));
            } {
                "%: Key % not found in both snapshots".format(this.class.name, key).warn;
            }
        };

        this.prRestoreSnapshot(interpolatedSnapshot);

        this.changed();
    }

    savePresetsToFile{|filePath|
        var params = this.prAsParamsDict();
        var preset = (
            // : all,
            snapshots: snapshots,
            currentValues: params
        );

        preset.writeArchive(filePath);

    }

    loadPreset{|filePath|
        var preset = Object.readArchive(filePath);
        if(preset.isNil) {
            "%: Failed to load preset from file %".format(this.class.name, filePath).error;
        } {
            snapshots.clear;

            preset.snapshots.keysValuesDo{ |key, snapshot|
                snapshots.put(key, snapshot);
            };

            this.prRestoreSnapshot(preset.currentValues);
            this.changed();
        }
    }

    // Should receive an IdentityDictionary of key-values
    prRestoreSnapshot{|valuesDictionary|
        this.subclassResponsibility(thisMethod);
    }

    // Should return an IdentityDictionary of key-values
    prAsParamsDict{
        this.subclassResponsibility(thisMethod);
    }
}
