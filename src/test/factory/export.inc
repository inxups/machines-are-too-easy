        var groups = new java.util.LinkedHashMap<String,List<AssemblerRecipe>>();
        groups.put("assembler", AssemblerRecipeRegistry.recipes());
        groups.put("foundry", FoundryTile.RECIPES);
        for (var m : IndustrialMachine.values()) groups.put(m.key, m.recipes);
        var writer = new StringBuilder();
        groups.forEach((key,rs)-> {
            for(var r:rs) {
                writer.append(key+"|"+r.id()+"|");
                for(var in:r.itemInputs()) writer.append(in.item().getUnlocalizedName()+"*"+in.count()+"*"+in.subtype()+",");
                if(r.fluidInput()!=null) writer.append(r.fluidInput().translationKey()+"*"+r.fluidAmount()+",");
                if(r.secondary()!=null) writer.append(r.secondary().fluid().translationKey()+"*"+r.secondary().amount()+",");
                if(r.sourceBelow()!=null)writer.append("oil_source*1,");
                writer.append("|");
                for(var out:r.products())writer.append(out.getItem().getUnlocalizedName()+"*"+out.stackSize+"*"+out.getItemSubtype()+",");
                for(var out:r.fluids())writer.append(out.fluid().translationKey()+"*"+out.amount()+",");
                writer.append("|"+r.durationTicks()+"|"+r.energyPerTick()+"|"+r.generatedEnergy()+"\n");
            }
        });
        for(var r:CrusherTile.RECIPES)writer.append("crusher|"+r.id()+"|"+r.inputItem().getUnlocalizedName()+"*"+r.inputCount()+"|"+r.output().getItem().getUnlocalizedName()+"*"+r.output().stackSize+"|100|"+CrusherTile.ENERGY_PER_TICK+"|0\n");
        try {java.nio.file.Files.writeString(java.nio.file.Path.of("recipes.tsv"),writer);}catch(Exception e){throw new Error(e);}
